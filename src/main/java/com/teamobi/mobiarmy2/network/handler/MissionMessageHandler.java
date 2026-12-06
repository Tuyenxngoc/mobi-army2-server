package com.teamobi.mobiarmy2.network.handler;

import com.teamobi.mobiarmy2.constant.Cmd;
import com.teamobi.mobiarmy2.constant.GameString;
import com.teamobi.mobiarmy2.entity.Mission;
import com.teamobi.mobiarmy2.entity.User;
import com.teamobi.mobiarmy2.network.Message;
import com.teamobi.mobiarmy2.network.MessageSender;
import com.teamobi.mobiarmy2.network.Session;
import com.teamobi.mobiarmy2.server.MissionManager;

import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

public class MissionMessageHandler extends BaseMessageHandler {
    public MissionMessageHandler(Session session) {
        super(session);
    }

    MissionMessageHandler(Session session, MessageSender messageSender) {
        super(session, messageSender);
    }

    public void handleGetMissions(Message ms) throws IOException {
        if (us() == null || us().isNotWaiting()) {
            return;
        }
        byte action = ms.reader().readByte();
        if (action == 0) {
            sendMissionInfo();
        } else if (action == 1) {
            byte missionId = ms.reader().readByte();
            missionComplete(missionId);
        }
    }

    private void missionComplete(byte missionId) throws IOException {
        String message;
        Mission mission = MissionManager.getMissionById(missionId);
        User.MissionClaimResult claimResult = us().claimMission(mission);
        switch (claimResult) {
            case NOT_FOUND -> message = GameString.MISSION_NOT_FOUND;
            case NOT_COMPLETED -> message = GameString.MISSION_NOT_COMPLETED;
            case ALREADY_COMPLETED -> message = GameString.MISSION_COMPLETED;
            case SUCCESS -> {
                sendMissionInfo();
                message = GameString.createMissionCompleteMessage(mission.getReward());
            }
            default -> message = GameString.MISSION_NOT_FOUND;
        }
        messageSender.sendMoneyErrorMessage(us(), message);
    }

    private void sendMissionInfo() throws IOException {
        User user = us();
        Message ms = new Message(Cmd.MISSISON);
        DataOutputStream ds = ms.writer();
        synchronized (user) {
            int[] progressArr = user.getMission();
            byte[] levelArr = user.getMissionLevel();
            if (progressArr != null && levelArr != null) {
                for (Map.Entry<Byte, List<Byte>> entry : MissionManager.MISSIONS_BY_TYPE.entrySet()) {
                    byte missionType = entry.getKey();
                    if (missionType < 0 || missionType >= progressArr.length || missionType >= levelArr.length) {
                        continue;
                    }
                    byte currentLevel = levelArr[missionType] < 1 ? 1 : levelArr[missionType];
                    Mission mission = MissionManager.getMissionByTypeAndLevel(missionType, currentLevel);
                    if (mission == null) {
                        continue;
                    }
                    int progress = Math.max(0, progressArr[missionType]);
                    ds.writeByte(mission.getId());
                    ds.writeByte(mission.getLevel());
                    ds.writeUTF(mission.getName());
                    ds.writeUTF(mission.getReward());
                    ds.writeInt(mission.getRequirement());
                    ds.writeInt(Math.min(progress, mission.getRequirement()));
                    ds.writeBoolean(progress >= mission.getRequirement());
                }
            }
        }
        ds.flush();
        sendMessage(ms);
    }
}
