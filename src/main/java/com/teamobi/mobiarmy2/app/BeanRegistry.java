package com.teamobi.mobiarmy2.app;

import com.teamobi.mobiarmy2.config.HikariCPConfig;
import com.teamobi.mobiarmy2.config.ServerConfig;
import com.teamobi.mobiarmy2.dao.*;
import com.teamobi.mobiarmy2.network.MessageSender;
import com.teamobi.mobiarmy2.server.DailyMissionManager;
import com.teamobi.mobiarmy2.server.ExchangeLimitManager;
import com.teamobi.mobiarmy2.server.HikariCPManager;
import com.teamobi.mobiarmy2.server.RoomManager;
import com.teamobi.mobiarmy2.server.ServerManager;
import com.teamobi.mobiarmy2.service.*;

public class BeanRegistry {
    public static void registerBeans() {
        ApplicationContext context = ApplicationContext.getInstance();

        context.registerBean(ServerConfig.class, new ServerConfig());
        DailyMissionManager.DAILY_MISSION_COUNT = context.getBean(ServerConfig.class).getDailyMissionCount();
        context.registerBean(HikariCPConfig.class, new HikariCPConfig());

        context.registerBean(HikariCPManager.class, new HikariCPManager(context.getBean(HikariCPConfig.class)));

        context.registerBean(AccountDAO.class, new AccountDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(CaptionLevelDAO.class, new CaptionLevelDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(CharacterDAO.class, new CharacterDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(ClanDAO.class, new ClanDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(ClanShopDAO.class, new ClanShopDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(EquipmentDAO.class, new EquipmentDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(ExperienceLevelDAO.class, new ExperienceLevelDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(FabricateItemDAO.class, new FabricateItemDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(FightItemDAO.class, new FightItemDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(FormulaDAO.class, new FormulaDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(GiftCodeDAO.class, new GiftCodeDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(MapDAO.class, new MapDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(MissionDAO.class, new MissionDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(DailyMissionDAO.class, new DailyMissionDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(PaymentDAO.class, new PaymentDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(RankingDAO.class, new RankingDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(SpecialItemDAO.class, new SpecialItemDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(UserCharacterDAO.class, new UserCharacterDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(UserDAO.class, new UserDAO(context.getBean(HikariCPManager.class)));
        context.registerBean(UserGiftCodeDAO.class, new UserGiftCodeDAO(context.getBean(HikariCPManager.class)));

        context.registerBean(GameDataService.class, new GameDataService(
                context.getBean(MapDAO.class),
                context.getBean(CharacterDAO.class),
                context.getBean(EquipmentDAO.class),
                context.getBean(CaptionLevelDAO.class),
                context.getBean(FightItemDAO.class),
                context.getBean(ClanShopDAO.class),
                context.getBean(SpecialItemDAO.class),
                context.getBean(FormulaDAO.class),
                context.getBean(PaymentDAO.class),
                context.getBean(MissionDAO.class),
                context.getBean(DailyMissionDAO.class),
                context.getBean(ExperienceLevelDAO.class),
                context.getBean(FabricateItemDAO.class)
        ));
        context.registerBean(LeaderboardService.class, new LeaderboardService(context.getBean(RankingDAO.class)));
        context.registerBean(UserPersistenceService.class, new UserPersistenceService(
                context.getBean(HikariCPManager.class),
                context.getBean(UserDAO.class),
                context.getBean(UserCharacterDAO.class)));
        context.registerBean(ClanService.class, new ClanService(
                context.getBean(ClanDAO.class),
                context.getBean(HikariCPManager.class),
                context.getBean(UserPersistenceService.class)));
        context.registerBean(LoginRateLimiterService.class, new LoginRateLimiterService());
        context.registerBean(ConnectionBlockerService.class, new ConnectionBlockerService());

        context.registerBean(ExchangeLimitManager.class, new ExchangeLimitManager());
        context.registerBean(RoomManager.class, new RoomManager(context.getBean(ServerConfig.class)));
        context.registerBean(ServerManager.class, new ServerManager(
                context.getBean(ServerConfig.class),
                context.getBean(GameDataService.class),
                context.getBean(LeaderboardService.class),
                context.getBean(RoomManager.class),
                context.getBean(ExchangeLimitManager.class),
                context.getBean(HikariCPManager.class)));
        context.registerBean(UserAutoSaveService.class, new UserAutoSaveService(
                context.getBean(ServerManager.class),
                context.getBean(UserPersistenceService.class)));
        context.getBean(ServerManager.class).setUserAutoSaveService(context.getBean(UserAutoSaveService.class));
        context.registerBean(MessageSender.class, new MessageSender(context.getBean(ServerManager.class)));
        context.registerBean(MaintenanceService.class, new MaintenanceService(
                context.getBean(ServerManager.class),
                context.getBean(MessageSender.class)));
    }
}