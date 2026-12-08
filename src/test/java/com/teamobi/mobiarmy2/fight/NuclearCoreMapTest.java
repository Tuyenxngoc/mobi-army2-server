package com.teamobi.mobiarmy2.fight;

import com.teamobi.mobiarmy2.app.ApplicationContext;
import com.teamobi.mobiarmy2.constant.GameConstants;
import com.teamobi.mobiarmy2.entity.ArmyMap;
import com.teamobi.mobiarmy2.entity.Room;
import com.teamobi.mobiarmy2.entity.User;
import com.teamobi.mobiarmy2.fight.boss.BigBoom;
import com.teamobi.mobiarmy2.fight.boss.Robot;
import com.teamobi.mobiarmy2.fight.boss.SmallBoom;
import com.teamobi.mobiarmy2.network.MessageSender;
import com.teamobi.mobiarmy2.server.MapManager;
import com.teamobi.mobiarmy2.server.RoomManager;
import com.teamobi.mobiarmy2.service.ClanService;
import com.teamobi.mobiarmy2.util.Utils;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NuclearCoreMapTest {

    @Test
    void mapBinaryIconBricksAndSpawnsAreValid() {
        byte[] data = Utils.getFile(GameConstants.MAP_PATH + "/56_Boss_LoPhanUng.map");
        assertNotNull(data, "56_Boss_LoPhanUng.map must exist");
        assertTrue(new File(GameConstants.MAP_LOGO_PATH + "/56_Boss_LoPhanUng.map.png").exists());

        ArmyMap armyMap = new ArmyMap();
        armyMap.setId(FightManager.NUCLEAR_CORE_MAP_ID);
        armyMap.setName("Lò phản ứng");
        armyMap.setFileName("56_Boss_LoPhanUng.map");
        armyMap.setData(data);
        MapManager.addMap(armyMap);

        FightMapManager fm = new FightMapManager();
        fm.loadMapId(FightManager.NUCLEAR_CORE_MAP_ID);
        assertEquals(1050, fm.getWidth());
        assertEquals(520, fm.getHeight());
        assertEquals(125, fm.getMapTiles().size());
        assertTrue(fm.getMapTiles().size() <= 127, "J2ME reads tileCount as signed byte (<= 127)");

        boolean hasIndestructibleSteel = false;
        boolean hasDestroyableBridge = false;
        for (MapTile tile : fm.getMapTiles()) {
            assertNotNull(tile.getImage(), "Missing brick image for brickId=" + tile.getBrickId());
            if (tile.getBrickId() == 79) {
                assertFalse(tile.isDestroyable(), "Steel deck 79 must be indestructible");
                hasIndestructibleSteel = true;
            }
            if (tile.getBrickId() == 21) {
                assertTrue(tile.isDestroyable(), "Energy bridge 21 must be destroyable");
                hasDestroyableBridge = true;
            }
        }
        assertTrue(hasIndestructibleSteel);
        assertTrue(hasDestroyableBridge);

        List<short[]> spawns = fm.getRandomPlayerPositions(8);
        assertEquals(8, spawns.size());
        for (short[] pos : spawns) {
            assertFalse(fm.isCollision(pos[0], pos[1]), "Spawn must not be buried in terrain");
            boolean hasGround = false;
            for (int dy = 1; dy <= 15; dy++) {
                if (fm.isCollision(pos[0], (short) (pos[1] + dy))) {
                    hasGround = true;
                    break;
                }
            }
            assertTrue(hasGround, "Spawn must have ground below");
        }
    }

    @Test
    void roomManagerRegistersNuclearCoreAndContinuousRoom() {
        ApplicationContext ctx = ApplicationContext.getInstance();
        ctx.registerBean(MessageSender.class, new MessageSender(null));
        ctx.registerBean(ClanService.class, new ClanService(null, null, null));
        try {
            RoomManager rm = new RoomManager();
            rm.init();
            Room nuclearRoom = rm.getRooms()[rm.getStartMapBoss() + 10];
            assertEquals(FightManager.NUCLEAR_CORE_MAP_ID, nuclearRoom.getMapId());
            assertFalse(nuclearRoom.isContinuous());
            assertTrue(rm.getRooms()[rm.getStartMapBoss() + RoomManager.BOSS_ROOM_NAME.length - 1].isContinuous());
        } finally {
            ctx.clearDependencies();
        }
    }

    @Test
    void killingRobotOnMap42SpawnsTwoSmallBoomsBeforeMatchEndCheck() throws Exception {
        byte[] data = Utils.getFile(GameConstants.MAP_PATH + "/56_Boss_LoPhanUng.map");
        ArmyMap armyMap = new ArmyMap();
        armyMap.setId(FightManager.NUCLEAR_CORE_MAP_ID);
        armyMap.setName("Lò phản ứng");
        armyMap.setFileName("56_Boss_LoPhanUng.map");
        armyMap.setData(data);
        MapManager.addMap(armyMap);

        FightManager fm = new FightManager(null, null, null);
        MatchStartSnapshot snapshot = new MatchStartSnapshot(
                1L, (byte) 5, FightManager.NUCLEAR_CORE_MAP_ID, 0, (byte) 3, false, new User[8], new byte[8][]
        );
        setField(fm, "currentMatch", snapshot);
        setField(fm, "startTime", System.currentTimeMillis());
        fm.getFightMapManager().loadMapId(FightManager.NUCLEAR_CORE_MAP_ID);

        Player player = new Player(fm, (byte) 0, (short) 165, (short) 435, (short) 24, (short) 24, 1000, 0);
        player.setIndex((byte) 0);
        player.setFlying(true);
        player.setTeamBlue(true);
        fm.getPlayers()[0] = player;

        setField(fm, "totalPlayers", 8);
        setField(fm, "playerTurn", 0);
        setField(fm, "isBossTurn", false);
        setField(fm, "phase", FightPhase.PLAYER_ACTION);
        setField(fm, "hasActionInTurn", true);

        invokeNoArg(fm, "initMapBosses");
        List<Boss> initial = aliveBosses(fm);
        long robotCount = initial.stream().filter(b -> b instanceof Robot).count();
        long boomCount = initial.stream().filter(b -> b instanceof BigBoom).count();
        assertEquals(3, robotCount, "3 players should spawn 3 Robots");
        assertEquals(3, boomCount, "3 players should spawn 3 BigBooms");

        // Mark all bosses dead except one Robot, then kill that last Robot by the player
        Robot lastRobot = (Robot) initial.stream().filter(b -> b instanceof Robot).findFirst().orElseThrow();
        for (Boss b : initial) {
            if (b != lastRobot) {
                b.setDead(true);
            }
        }
        lastRobot.die();
        lastRobot.onKilledBy(player);
        // Duplicate kill credit must not queue extra SmallBooms
        lastRobot.onKilledBy(player);

        invokeNoArg(fm, "advanceTurn");
        List<Boss> afterKill = aliveBosses(fm);
        assertEquals(2, afterKill.size(), "Killing last Robot on map 42 must spawn 2 SmallBooms");
        assertTrue(afterKill.stream().allMatch(b -> b instanceof SmallBoom && b.getMaxHp() == 650));
        assertNotEquals(FightPhase.SETTLING, getField(fm, "phase"), "Match must continue for spawned SmallBooms");

        // On another map (e.g. map 33), killing a Robot must NOT spawn SmallBooms
        FightManager otherFm = new FightManager(null, null, null);
        MatchStartSnapshot map33 = new MatchStartSnapshot(
                2L, (byte) 5, (byte) 33, 0, (byte) 1, false, new User[8], new byte[8][]
        );
        setField(otherFm, "currentMatch", map33);
        Robot otherRobot = new Robot(otherFm, (short) 500, (short) 200, 2600);
        otherRobot.die();
        otherRobot.onKilledBy(player);
        @SuppressWarnings("unchecked")
        List<Boss> pending = (List<Boss>) getField(otherFm, "pendingBosses");
        assertTrue(pending.isEmpty(), "Robot on non-42 map must not spawn SmallBooms");
    }

    @Test
    void energyLeakAddsTwentyAngryToAlivePlayersEveryFourTurns() throws Exception {
        FightManager fm = new FightManager(null, null, null);
        MatchStartSnapshot snapshot = new MatchStartSnapshot(
                1L, (byte) 5, FightManager.NUCLEAR_CORE_MAP_ID, 0, (byte) 2, false, new User[8], new byte[8][]
        );
        setField(fm, "currentMatch", snapshot);

        Player alive1 = new Player(fm, (byte) 0, (short) 100, (short) 435, (short) 24, (short) 24, 1000, 0);
        alive1.setIndex((byte) 0);
        alive1.setTeamBlue(true);
        Player alive2 = new Player(fm, (byte) 0, (short) 165, (short) 435, (short) 24, (short) 24, 1000, 0);
        alive2.setIndex((byte) 1);
        alive2.setTeamBlue(true);
        alive2.setAngry((byte) 90);
        Player deadPlayer = new Player(fm, (byte) 0, (short) 235, (short) 435, (short) 24, (short) 24, 1000, 0);
        deadPlayer.setIndex((byte) 2);
        deadPlayer.setTeamBlue(true);
        deadPlayer.setDead(true);

        fm.getPlayers()[0] = alive1;
        fm.getPlayers()[1] = alive2;
        fm.getPlayers()[2] = deadPlayer;
        fm.getPlayers()[8] = new Robot(fm, (short) 700, (short) 177, 2600);
        setField(fm, "totalPlayers", 9);

        // Turn 3 -> no leak
        setField(fm, "turnCount", 3);
        invokeNoArg(fm, "maybeTriggerNuclearEnergyLeak");
        assertEquals(0, alive1.getAngry());
        assertEquals(90, alive2.getAngry());

        // Turn 4 -> +20 angry for alive players, capped at 100, dead player unchanged
        setField(fm, "turnCount", 4);
        invokeNoArg(fm, "maybeTriggerNuclearEnergyLeak");
        assertEquals(20, alive1.getAngry());
        assertEquals(100, alive2.getAngry());
        assertEquals(0, deadPlayer.getAngry());

        // Turn 8 -> another +20 angry
        setField(fm, "turnCount", 8);
        invokeNoArg(fm, "maybeTriggerNuclearEnergyLeak");
        assertEquals(40, alive1.getAngry());
    }

    private static List<Boss> aliveBosses(FightManager fm) {
        List<Boss> list = new ArrayList<>();
        for (int i = 8; i < fm.getTotalPlayers(); i++) {
            if (fm.getPlayers()[i] instanceof Boss boss && !boss.isDead()) {
                list.add(boss);
            }
        }
        return list;
    }

    private static void invokeNoArg(Object target, String methodName) throws Exception {
        Method m = target.getClass().getDeclaredMethod(methodName);
        m.setAccessible(true);
        m.invoke(target);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    private static Object getField(Object target, String name) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(target);
    }
}
