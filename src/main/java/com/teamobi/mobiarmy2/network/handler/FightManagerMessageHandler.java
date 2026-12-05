package com.teamobi.mobiarmy2.network.handler;

import com.teamobi.mobiarmy2.constant.Cmd;
import com.teamobi.mobiarmy2.constant.GameString;
import com.teamobi.mobiarmy2.constant.UserState;
import com.teamobi.mobiarmy2.fight.MapHole;
import com.teamobi.mobiarmy2.fight.TrainingManager;
import com.teamobi.mobiarmy2.network.Message;
import com.teamobi.mobiarmy2.network.Session;
import com.teamobi.mobiarmy2.server.FightItemManager;
import com.teamobi.mobiarmy2.server.RoomManager;
import com.teamobi.mobiarmy2.server.ServerManager;
import com.teamobi.mobiarmy2.util.Utils;
import lombok.extern.slf4j.Slf4j;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class FightManagerMessageHandler extends BaseMessageHandler {
    private final ServerManager serverManager;

    public FightManagerMessageHandler(Session session, ServerManager serverManager) {
        super(session);
        this.serverManager = serverManager;
    }

    public void movePlayer(Message ms) throws IOException {
        if (us().getState() != UserState.FIGHTING) {
            return;
        }

        DataInputStream dis = ms.reader();
        short x = dis.readShort();
        short y = dis.readShort();
        fm().handlePlayerMove(us().getUserId(), x, y);
    }

    public void handleShot(Message ms) throws IOException {
        if (us().getState() != UserState.FIGHTING) {
            return;
        }
        DataInputStream dis = ms.reader();
        byte bullId = dis.readByte();
        short x = dis.readShort();
        short y = dis.readShort();
        short angle = (short) Utils.clamp(dis.readShort(), -360, 360);
        byte force = (byte) Utils.clamp(dis.readByte(), 0, 30);
        byte force2 = 0;
        if (bullId == 17 || bullId == 19) {
            force2 = (byte) Utils.clamp(dis.readByte(), 0, 30);
        }
        byte numShoot = dis.readByte();

        fm().handlePlayerShoot(us().getUserId(), bullId, x, y, angle, force, force2, numShoot);
    }

    /**
     * Parses the accumulated holes reported by the shooter's client ({@link Cmd#CHECK_MAKE_HOLE}) and forwards
     * them to the fight for verification, resync if needed, and ack.
     */
    public void handleCheckMakeHole(Message ms) throws IOException {
        if (us().getState() != UserState.FIGHTING || fm() == null) {
            return;
        }
        DataInputStream dis = ms.reader();
        // Client ghi size bằng writeByte; đọc không dấu để không bị âm nếu danh sách tích lũy vượt 127
        int count = dis.readUnsignedByte();
        List<MapHole> holes = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            short tileIndex = dis.readShort();
            short x = dis.readShort();
            short y = dis.readShort();
            byte holeType = dis.readByte();
            holes.add(new MapHole(tileIndex, x, y, holeType));
        }
        fm().checkClientHoles(us().getUserId(), holes);
    }

    public void handleUseItem(Message ms) throws IOException {
        if (us().getState() != UserState.FIGHTING) {
            return;
        }
        byte itemIndex = ms.reader().readByte();
        if (itemIndex != 100) {
            if (itemIndex < 0 || itemIndex >= FightItemManager.FIGHT_ITEMS.size()) {
                return;
            }

            if (us().getItemFightQuantity(itemIndex) < 1) {
                return;
            }
        }
        fm().useItem(us().getUserId(), itemIndex);
    }

    public void skipTurn() {
        if (us().getState() != UserState.FIGHTING) {
            return;
        }
        fm().skipTurn(us().getUserId());
    }

    public void updateCoordinates(Message ms) throws IOException {
        if (us().getState() != UserState.FIGHTING) {
            return;
        }
        DataInputStream dis = ms.reader();
        short x = dis.readShort();
        short y = dis.readShort();
        fm().updatePlayerCoordinates(us().getUserId(), x, y);
    }

    public void handleCheckCross(Message ms) throws IOException {
        DataInputStream dis = ms.reader();
        int size = dis.readByte();
        int[] x = new int[size];
        int[] y = new int[size];
        for (byte i = 0; i < size; i++) {
            x[i] = dis.readInt();
            y[i] = dis.readInt();
        }
        // Danh sách tọa độ (x, y) của các điểm nổ / điểm giao cắt đạn lên server.
    }

    public void enterTrainingMap() throws IOException {
        initializeTrainingManager();
        Message ms = new Message(Cmd.TRAINING_MAP);
        DataOutputStream ds = ms.writer();
        ds.writeByte(us().getTrainingManager().getMapId());
        ds.flush();
        sendMessage(ms);
    }

    public void startTraining(Message ms) throws IOException {
        byte type = ms.reader().readByte();

        initializeTrainingManager();

        if (type == 0) {//Start game
            if (us().isNotWaiting()) {
                return;
            }
            if (serverManager.isMaintenanceMode()) {
                messageSender.sendServerMessage(us(), GameString.MAINTENANCE_CANNOT_START_GAME);
                return;
            }

            us().setState(UserState.TRAINING);
            us().getTrainingManager().startGame();
        } else {//Out game
            if (us().getState() != UserState.TRAINING) {
                return;
            }

            us().setState(UserState.WAITING);
            us().getTrainingManager().stopTraining();
            // Bỏ tham chiếu để giải phóng bản sao map; lần tập sau sẽ tạo mới qua initializeTrainingManager()
            us().setTrainingManager(null);

            ms = new Message(Cmd.TRAINING);
            DataOutputStream ds = ms.writer();
            ds.writeByte(1);
            ds.flush();
            sendMessage(ms);
        }
    }

    public void trainShooting(Message ms) throws IOException {
        if (us().getState() != UserState.TRAINING) {
            return;
        }

        DataInputStream dis = ms.reader();
        byte bullId = dis.readByte();
        short x = dis.readShort();
        short y = dis.readShort();
        short angle = (short) Utils.clamp(dis.readShort(), -360, 360);
        byte force = (byte) Utils.clamp(dis.readByte(), 0, 30);
        byte force2 = 0;
        if (bullId == 17 || bullId == 19) {
            force2 = (byte) Utils.clamp(dis.readByte(), 0, 30);
        }
        byte numShoot = dis.readByte();

        us().getTrainingManager().handlePlayerShoot(us().getUserId(), bullId, x, y, angle, force, force2, numShoot);
    }

    private void initializeTrainingManager() {
        if (us().getTrainingManager() == null) {
            us().setTrainingManager(new TrainingManager(us(), RoomManager.TRAINING_MAP_ID));
        }
    }
}
