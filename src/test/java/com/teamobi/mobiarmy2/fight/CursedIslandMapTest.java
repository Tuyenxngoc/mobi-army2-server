package com.teamobi.mobiarmy2.fight;

import com.teamobi.mobiarmy2.app.ApplicationContext;
import com.teamobi.mobiarmy2.constant.GameConstants;
import com.teamobi.mobiarmy2.entity.ArmyMap;
import com.teamobi.mobiarmy2.entity.Room;
import com.teamobi.mobiarmy2.entity.User;
import com.teamobi.mobiarmy2.fight.boss.Ghost;
import com.teamobi.mobiarmy2.fight.boss.TRex;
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

class CursedIslandMapTest {

    @Test
    void mapBinaryIconBricksAndSpawnsAreValid() {
        byte[] data = Utils.getFile(GameConstants.MAP_PATH + "/55_Boss_DaoNguyenRua.map");
        assertNotNull(data, "55_Boss_DaoNguyenRua.map must exist");
        assertTrue(new File(GameConstants.MAP_LOGO_PATH + "/55_Boss_DaoNguyenRua.map.png").exists());

        ArmyMap armyMap = new ArmyMap();
        armyMap.setId(FightManager.CURSED_ISLAND_MAP_ID);
        armyMap.setName("Đảo nguyền rủa");
        armyMap.setFileName("55_Boss_DaoNguyenRua.map");
        armyMap.setData(data);
        MapManager.addMap(armyMap);

        FightMapManager fm = new FightMapManager();
        fm.loadMapId(FightManager.CURSED_ISLAND_MAP_ID);
        assertEquals(1100, fm.getWidth());
        assertEquals(520, fm.getHeight());
        assertEquals(27, fm.getMapTiles().size());
        for (MapTile tile : fm.getMapTiles()) {
            assertNotNull(tile.getImage(), "Missing brick image for brickId=" + tile.getBrickId());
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
    void centerGreenAltarDoublesAngryOnMap41() throws Exception {
        byte[] data = Utils.getFile(GameConstants.MAP_PATH + "/55_Boss_DaoNguyenRua.map");
        ArmyMap armyMap = new ArmyMap();
        armyMap.setId(FightManager.CURSED_ISLAND_MAP_ID);
        armyMap.setName("Đảo nguyền rủa");
        armyMap.setFileName("55_Boss_DaoNguyenRua.map");
        armyMap.setData(data);
        MapManager.addMap(armyMap);

        FightManager fm = new FightManager(null, null, null);
        MatchStartSnapshot snapshot = new MatchStartSnapshot(
                1L, (byte) 5, FightManager.CURSED_ISLAND_MAP_ID, 0, (byte) 2, false, new User[8], new byte[8][]
        );
        setField(fm, "currentMatch", snapshot);
        fm.getFightMapManager().loadMapId(FightManager.CURSED_ISLAND_MAP_ID);

        // Đứng trên đảo giữa đất xanh (brick 103 tại x=465..604, y=345) -> x2 tức giận
        Player onAltar = new Player(fm, (byte) 0, (short) 520, (short) 346, (short) 24, (short) 24, 1000, 0);
        onAltar.updateAngry(10);
        assertEquals(20, onAltar.getAngry());

        // Đứng trên đảo trái (brick 125) -> bình thường
        Player onLeft = new Player(fm, (byte) 0, (short) 200, (short) 375, (short) 24, (short) 24, 1000, 0);
        onLeft.updateAngry(10);
        assertEquals(10, onLeft.getAngry());
    }

    @Test
    void summonsGhostEveryFourTurnsWhileTRexAliveAndRegistersRoom() throws Exception {
        ApplicationContext ctx = ApplicationContext.getInstance();
        ctx.registerBean(MessageSender.class, new MessageSender(null));
        ctx.registerBean(ClanService.class, new ClanService(null, null, null));
        try {
            RoomManager rm = new RoomManager();
            rm.init();
            Room cursedRoom = rm.getRooms()[rm.getStartMapBoss() + 9];
            assertEquals(41, cursedRoom.getMapId());
            assertFalse(cursedRoom.isContinuous());
            assertTrue(rm.getRooms()[rm.getStartMapBoss() + RoomManager.BOSS_ROOM_NAME.length - 1].isContinuous());
        } finally {
            ctx.clearDependencies();
        }

        FightManager fm = new FightManager(null, null, null);
        MatchStartSnapshot snapshot = new MatchStartSnapshot(
                1L, (byte) 5, FightManager.CURSED_ISLAND_MAP_ID, 0, (byte) 2, false, new User[8], new byte[8][]
        );
        setField(fm, "currentMatch", snapshot);
        setField(fm, "startTime", System.currentTimeMillis());

        Player player = new Player(fm, (byte) 0, (short) 200, (short) 373, (short) 24, (short) 24, 1000, 0);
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
        assertTrue(initial.stream().anyMatch(b -> b instanceof TRex));
        assertTrue(initial.stream().anyMatch(b -> b instanceof VenomousSpider));
        assertTrue(initial.stream().anyMatch(b -> b instanceof Ghost));
        int initialCount = initial.size(); // 3 bosses (1 TRex, 1 Spider, 1 Ghost for 2 players)

        // Lượt 4: T-Rex còn sống và tổng boss < 6 -> triệu hồi thêm 1 Ghost
        setField(fm, "turnCount", 4);
        invokeNoArg(fm, "maybeSummonCursedIslandReinforcement");
        assertEquals(initialCount + 1, aliveBosses(fm).size());

        // Khi T-Rex chết -> không triệu hồi thêm nữa
        initial.stream().filter(b -> b instanceof TRex).forEach(b -> b.setDead(true));
        int countAfterTRexDead = aliveBosses(fm).size();
        setField(fm, "turnCount", 8);
        invokeNoArg(fm, "maybeSummonCursedIslandReinforcement");
        assertEquals(countAfterTRexDead, aliveBosses(fm).size());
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
