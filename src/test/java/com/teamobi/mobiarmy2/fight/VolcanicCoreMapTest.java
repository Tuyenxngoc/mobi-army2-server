package com.teamobi.mobiarmy2.fight;

import com.teamobi.mobiarmy2.app.ApplicationContext;
import com.teamobi.mobiarmy2.constant.GameConstants;
import com.teamobi.mobiarmy2.entity.ArmyMap;
import com.teamobi.mobiarmy2.entity.Room;
import com.teamobi.mobiarmy2.entity.User;
import com.teamobi.mobiarmy2.fight.boss.BigBoom;
import com.teamobi.mobiarmy2.fight.boss.RobotSpider;
import com.teamobi.mobiarmy2.fight.boss.VenomousSpider;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VolcanicCoreMapTest {

    @Test
    void mapBinaryIconCustomBricksAndSpawnsAreValid() {
        byte[] data = Utils.getFile(GameConstants.MAP_PATH + "/57_Boss_NuiLuaDungNham.map");
        assertNotNull(data, "57_Boss_NuiLuaDungNham.map must exist");
        assertTrue(new File(GameConstants.MAP_LOGO_PATH + "/57_Boss_NuiLuaDungNham.map.png").exists());

        for (int brickId = 133; brickId <= 140; brickId++) {
            assertTrue(new File(String.format(GameConstants.MAP_ICON_PATH, brickId)).exists(),
                    "Custom volcanic brick must exist: " + brickId);
        }

        ArmyMap armyMap = new ArmyMap();
        armyMap.setId(FightManager.VOLCANIC_CORE_MAP_ID);
        armyMap.setName("Núi lửa dung nham");
        armyMap.setFileName("57_Boss_NuiLuaDungNham.map");
        armyMap.setData(data);
        MapManager.addMap(armyMap);

        FightMapManager fm = new FightMapManager();
        fm.loadMapId(FightManager.VOLCANIC_CORE_MAP_ID);
        assertEquals(1050, fm.getWidth());
        assertEquals(520, fm.getHeight());
        assertEquals(102, fm.getMapTiles().size());
        assertTrue(fm.getMapTiles().size() <= 127, "J2ME reads tileCount as signed byte (<= 127)");

        for (MapTile tile : fm.getMapTiles()) {
            assertNotNull(tile.getImage(), "Missing brick image for brickId=" + tile.getBrickId());
            assertFalse(tile.isDestroyable(), "All volcanic steel/obsidian tiles (133..140) must be indestructible");
        }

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
    void roomManagerRegistersVolcanicCoreAndContinuousRoom() {
        ApplicationContext ctx = ApplicationContext.getInstance();
        ctx.registerBean(MessageSender.class, new MessageSender(null));
        ctx.registerBean(ClanService.class, new ClanService(null, null, null));
        try {
            RoomManager rm = new RoomManager();
            rm.init();
            Room volcanicRoom = rm.getRooms()[rm.getStartMapBoss() + 11];
            assertEquals(FightManager.VOLCANIC_CORE_MAP_ID, volcanicRoom.getMapId());
            assertFalse(volcanicRoom.isContinuous());
            assertTrue(rm.getRooms()[rm.getStartMapBoss() + RoomManager.BOSS_ROOM_NAME.length - 1].isContinuous());
        } finally {
            ctx.clearDependencies();
        }
    }

    @Test
    void abyssPoisonTargetsLowestPlayerAndHighGroundGrantsBonusAngry() throws Exception {
        FightManager fm = new FightManager(null, null, null);
        MatchStartSnapshot snapshot = new MatchStartSnapshot(
                1L, (byte) 5, FightManager.VOLCANIC_CORE_MAP_ID, 0, (byte) 4, false, new User[8], new byte[8][]
        );
        setField(fm, "currentMatch", snapshot);
        setField(fm, "startTime", System.currentTimeMillis());

        Player highPlayer = new Player(fm, (byte) 0, (short) 200, (short) 174, (short) 24, (short) 24, 1000, 0);
        highPlayer.setIndex((byte) 0);
        highPlayer.setFlying(true);
        highPlayer.setTeamBlue(true);

        Player lowPlayer = new Player(fm, (byte) 0, (short) 160, (short) 434, (short) 24, (short) 24, 1000, 0);
        lowPlayer.setIndex((byte) 1);
        lowPlayer.setFlying(true);
        lowPlayer.setTeamBlue(true);

        fm.getPlayers()[0] = highPlayer;
        fm.getPlayers()[1] = lowPlayer;
        setField(fm, "totalPlayers", 8);

        invokeNoArg(fm, "initMapBosses");
        List<Boss> bosses = aliveBosses(fm);
        assertEquals(3, bosses.stream().filter(b -> b instanceof RobotSpider).count());
        assertEquals(2, bosses.stream().filter(b -> b instanceof VenomousSpider).count());
        assertEquals(2, bosses.stream().filter(b -> b instanceof BigBoom).count());

        // Turn 3 -> no abyss poison
        setField(fm, "turnCount", 3);
        invokeNoArg(fm, "maybeTriggerVolcanicAbyssPoison");
        assertFalse(lowPlayer.isPoisoned());
        assertFalse(highPlayer.isPoisoned());

        // Turn 4 -> lowest player (y=434) gets poisoned
        setField(fm, "turnCount", 4);
        invokeNoArg(fm, "maybeTriggerVolcanicAbyssPoison");
        assertTrue(lowPlayer.isPoisoned());
        assertFalse(highPlayer.isPoisoned());

        // Advance turn to highPlayer -> standing at y=174 (<= 220) grants +20 angry (10 base + 10 high ground)
        setField(fm, "turnCount", 1);
        setField(fm, "playerTurn", 1);
        setField(fm, "bossTurn", 8);
        setField(fm, "isBossTurn", true);
        setField(fm, "phase", FightPhase.BOSS_ACTION);
        setField(fm, "hasActionInTurn", true);
        invokeNoArg(fm, "advanceTurn");
        assertEquals(20, highPlayer.getAngry(), "High-ground player should gain +20 angry on their turn");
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
}
