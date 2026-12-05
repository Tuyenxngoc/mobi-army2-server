package com.teamobi.mobiarmy2.network;

import com.teamobi.mobiarmy2.app.ApplicationContext;
import com.teamobi.mobiarmy2.config.ServerConfig;
import com.teamobi.mobiarmy2.constant.Cmd;
import com.teamobi.mobiarmy2.dao.*;
import com.teamobi.mobiarmy2.entity.User;
import com.teamobi.mobiarmy2.network.handler.*;
import com.teamobi.mobiarmy2.server.ExchangeLimitManager;
import com.teamobi.mobiarmy2.server.HikariCPManager;
import com.teamobi.mobiarmy2.server.RoomManager;
import com.teamobi.mobiarmy2.server.ServerManager;
import com.teamobi.mobiarmy2.service.ClanService;
import com.teamobi.mobiarmy2.service.LeaderboardService;
import com.teamobi.mobiarmy2.service.LoginRateLimiterService;
import com.teamobi.mobiarmy2.service.UserPersistenceService;
import io.netty.channel.Channel;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

import java.util.Set;
import java.util.concurrent.*;

@Slf4j
public class Session {
    private static final ExecutorService VIRTUAL_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();
    private static final Message POISON_PILL = new PoisonMessage();
    private static final Set<Byte> WHITE_LIST_CMDS = Set.of(
            Cmd.GET_KEY,
            Cmd.LOGIN,
            Cmd.REGISTER_2,
            Cmd.SET_PROVIDER,
            Cmd.VERSION_CODE,
            Cmd.GET_STRING);

    @Getter
    private final long sessionId;
    private final Channel channel;

    @Getter
    private final String ipAddress;

    @Setter
    @Getter
    private String platform;

    @Setter
    @Getter
    private String version;

    @Setter
    @Getter
    private byte provider = -1;

    @Setter
    @Getter
    private String agent;

    @Getter
    @Setter
    private User user;

    private final MessageRouter messageRouter;
    private final BlockingQueue<Message> messageQueue = new LinkedBlockingQueue<>();
    private volatile boolean running = true;

    public Session(long sessionId, Channel channel) {
        this.sessionId = sessionId;
        this.channel = channel;
        this.ipAddress = channel.remoteAddress().toString();

        ApplicationContext ctx = ApplicationContext.getInstance();
        AuthMessageHandler authMessageHandler = new AuthMessageHandler(
                this,
                ctx.getBean(LoginRateLimiterService.class),
                ctx.getBean(UserDAO.class),
                ctx.getBean(AccountDAO.class),
                ctx.getBean(UserCharacterDAO.class),
                ctx.getBean(ServerConfig.class),
                ctx.getBean(ServerManager.class),
                ctx.getBean(HikariCPManager.class),
                ctx.getBean(UserPersistenceService.class));
        this.messageRouter = new MessageRouter(authMessageHandler);

        VIRTUAL_EXECUTOR.submit(this::processLoop);
    }

    void sendMessage(Message msg) {
        if (msg == null || channel == null || !channel.isActive()) {
            return;
        }

        if (log.isDebugEnabled()) {
            log.debug("Server sends ms {} to client {}", Cmd.getCmdNameByValue(msg.getCommand()), sessionId);
        }

        channel.writeAndFlush(msg);
    }

    private void processLoop() {
        try {
            while (running) {
                Message msg = messageQueue.take();

                // Check for poison pill
                if (msg instanceof PoisonMessage) {
                    break;
                }

                messageRouter.onMessage(msg);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            // Cleanup on exit
            if (isUserLoggedIn()) {
                messageRouter.getAuthMessageHandler().handleUserLogoutCleanup();
            }
        }
    }

    public void enqueueMessage(Message msg) {
        if (!running || !isActive() || !isAuthorized(msg)) {
            return;
        }

        if (!messageQueue.offer(msg)) {
            log.warn("Failed to enqueue message for session {}, queue might be full", sessionId);
        }
    }

    public boolean isActive() {
        return channel != null && channel.isActive();
    }

    private boolean isAuthorized(Message msg) {
        if (WHITE_LIST_CMDS.contains(msg.getCommand())) {
            return true;
        }
        return isUserLoggedIn();
    }

    private boolean isUserLoggedIn() {
        return user != null && user.isLogged();
    }

    public void closeChannel() {
        if (isActive()) {
            channel.close();
        }
    }

    public void cleanup() {
        if (!running) {
            return;
        }
        running = false;

        messageQueue.clear();
        messageQueue.offer(POISON_PILL);
    }

    public void registerHandlers() {
        ApplicationContext context = ApplicationContext.getInstance();

        UserDAO userDAO = context.getBean(UserDAO.class);
        UserCharacterDAO userCharacterDAO = context.getBean(UserCharacterDAO.class);
        LeaderboardService leaderboardService = context.getBean(LeaderboardService.class);
        GiftCodeDAO giftCodeDAO = context.getBean(GiftCodeDAO.class);
        UserGiftCodeDAO userGiftCodeDAO = context.getBean(UserGiftCodeDAO.class);
        ClanService clanService = context.getBean(ClanService.class);

        ServerManager serverManager = context.getBean(ServerManager.class);
        HikariCPManager hikariCPManager = context.getBean(HikariCPManager.class);
        UserPersistenceService userPersistenceService = context.getBean(UserPersistenceService.class);
        ClanMessageHandler clanMessageHandler = new ClanMessageHandler(this, clanService);
        FriendMessageHandler friendMessageHandler = new FriendMessageHandler(this, userDAO, serverManager);
        ShopMessageHandler shopMessageHandler = new ShopMessageHandler(this, userCharacterDAO, hikariCPManager, userPersistenceService);
        ResourceMessageHandler resourceMessageHandler = new ResourceMessageHandler(this,
                context.getBean(ServerConfig.class));
        MissionMessageHandler missionMessageHandler = new MissionMessageHandler(this);
        FormulaMessageHandler formulaMessageHandler = new FormulaMessageHandler(this);
        RoomMessageHandler roomMessageHandler = new RoomMessageHandler(this, context.getBean(RoomManager.class));
        FightWaitMessageHandler fightWaitMessageHandler = new FightWaitMessageHandler(this, userDAO, serverManager);
        FightManagerMessageHandler fightManagerMessageHandler = new FightManagerMessageHandler(this, serverManager);
        InventoryMessageHandler inventoryMessageHandler = new InventoryMessageHandler(this,
                context.getBean(ServerConfig.class), context.getBean(ExchangeLimitManager.class));
        LeaderboardMessageHandler leaderboardMessageHandler = new LeaderboardMessageHandler(this, leaderboardService);
        SpinMessageHandler spinMessageHandler = new SpinMessageHandler(this);
        PaymentMessageHandler paymentMessageHandler = new PaymentMessageHandler(this, giftCodeDAO, userGiftCodeDAO, hikariCPManager, userPersistenceService);
        CharacterMessageHandler characterMessageHandler = new CharacterMessageHandler(this);

        messageRouter.setClanMessageHandler(clanMessageHandler);
        messageRouter.setFriendMessageHandler(friendMessageHandler);
        messageRouter.setShopMessageHandler(shopMessageHandler);
        messageRouter.setResourceMessageHandler(resourceMessageHandler);
        messageRouter.setMissionMessageHandler(missionMessageHandler);
        messageRouter.setFormulaMessageHandler(formulaMessageHandler);
        messageRouter.setRoomMessageHandler(roomMessageHandler);
        messageRouter.setFightWaitMessageHandler(fightWaitMessageHandler);
        messageRouter.setFightManagerMessageHandler(fightManagerMessageHandler);
        messageRouter.setInventoryMessageHandler(inventoryMessageHandler);
        messageRouter.setLeaderboardMessageHandler(leaderboardMessageHandler);
        messageRouter.setSpinMessageHandler(spinMessageHandler);
        messageRouter.setPaymentMessageHandler(paymentMessageHandler);
        messageRouter.setCharacterMessageHandler(characterMessageHandler);
    }

    public static void shutdownExecutor() {
        VIRTUAL_EXECUTOR.shutdown();
        try {
            if (!VIRTUAL_EXECUTOR.awaitTermination(10, TimeUnit.SECONDS)) {
                log.warn("Executor did not terminate in time, forcing shutdown...");
                VIRTUAL_EXECUTOR.shutdownNow();
            }
        } catch (InterruptedException e) {
            log.error("Interrupted while waiting for executor shutdown", e);
            VIRTUAL_EXECUTOR.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
