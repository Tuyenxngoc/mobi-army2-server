package com.teamobi.mobiarmy2.service;

import com.teamobi.mobiarmy2.constant.GameConstants;
import com.teamobi.mobiarmy2.dao.ClanDAO;
import com.teamobi.mobiarmy2.dto.json.ClanItemJson;
import com.teamobi.mobiarmy2.entity.ClanItemShop;
import com.teamobi.mobiarmy2.entity.EquipmentChest;
import com.teamobi.mobiarmy2.entity.LevelXpRequired;
import com.teamobi.mobiarmy2.entity.User;
import com.teamobi.mobiarmy2.fight.Player;
import com.teamobi.mobiarmy2.server.ClanItemManager;
import com.teamobi.mobiarmy2.server.ClanXpManager;
import com.teamobi.mobiarmy2.server.HikariCPManager;
import com.teamobi.mobiarmy2.util.Utils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClanFlowTest {

    @BeforeEach
    void setUp() {
        ClanItemManager.CLAN_ITEM_MAP.clear();
        for (byte id = 1; id <= 16; id++) {
            ClanItemManager.addClanItemShop(new ClanItemShop(id, (byte) 1, "Item " + id, (byte) 2, (byte) 1, 10000, 10));
        }
        ClanXpManager.LEVEL_XP_REQUIRED_LIST.clear();
        ClanXpManager.LEVEL_XP_REQUIRED_LIST.add(new LevelXpRequired((short) 1, 0));
        ClanXpManager.LEVEL_XP_REQUIRED_LIST.add(new LevelXpRequired((short) 2, 100));
        ClanXpManager.LEVEL_XP_REQUIRED_LIST.add(new LevelXpRequired((short) 3, 300));
    }

    @AfterEach
    void tearDown() {
        ClanItemManager.CLAN_ITEM_MAP.clear();
        ClanXpManager.LEVEL_XP_REQUIRED_LIST.clear();
    }

    private User createClanUser(byte characterId) {
        User user = new User(null, null);
        user.setUserId(100);
        user.setClanId((short) 1);
        user.setActiveCharacterId(characterId);
        user.setLevels(new int[10]);
        user.setCharacterEquips(new EquipmentChest[10][6]);
        user.getLevels()[characterId] = 10;
        return user;
    }

    @Test
    void item15Gives30PercentDefenseToCanonAndAkOnlyNotGranos() {
        boolean[] clanItems = new boolean[16];
        clanItems[14] = true; // ID 15: +30% Phòng thủ cho Canon (0) và AK (1)
        int[] baseAbilities = new int[]{1000, 100, 1000, 500};

        Player canon = new Player(null, createClanUser((byte) 0), (byte) 0, true, (short) 0, (short) 0, new byte[8], baseAbilities, clanItems);
        Player ak = new Player(null, createClanUser((byte) 1), (byte) 1, true, (short) 0, (short) 0, new byte[8], baseAbilities, clanItems);
        Player granos = new Player(null, createClanUser((byte) 5), (byte) 2, true, (short) 0, (short) 0, new byte[8], baseAbilities, clanItems);

        assertEquals(1300, canon.getDefense(), "Canon (characterId=0) must receive +30% defense");
        assertEquals(1300, ak.getDefense(), "AK (characterId=1) must receive +30% defense");
        assertEquals(1000, granos.getDefense(), "Granos (characterId=5) must NOT receive Canon/AK defense bonus");
    }

    @Test
    void item16Gives15PercentDamageToProtonAndKingKongOnly() {
        boolean[] clanItems = new boolean[16];
        clanItems[15] = true; // ID 16: +15% Sức mạnh cho King Kong (3) và Proton (2)
        int[] baseAbilities = new int[]{1000, 200, 500, 500};

        Player proton = new Player(null, createClanUser((byte) 2), (byte) 0, true, (short) 0, (short) 0, new byte[8], baseAbilities, clanItems);
        Player kingKong = new Player(null, createClanUser((byte) 3), (byte) 1, true, (short) 0, (short) 0, new byte[8], baseAbilities, clanItems);
        Player canon = new Player(null, createClanUser((byte) 0), (byte) 2, true, (short) 0, (short) 0, new byte[8], baseAbilities, clanItems);

        assertEquals(230, proton.getDamagePercent(), "Proton (characterId=2) must receive +15% damagePercent");
        assertEquals(230, kingKong.getDamagePercent(), "King Kong (characterId=3) must receive +15% damagePercent");
        assertEquals(200, canon.getDamagePercent(), "Canon (characterId=0) must NOT receive King Kong/Proton bonus");
    }

    @Test
    void playerHandlesShortClanItemsArraySafelyWithoutOutOfBounds() {
        boolean[] shortArray = new boolean[3];
        shortArray[0] = true;
        int[] baseAbilities = new int[]{1000, 100, 500, 500};

        Player player = assertDoesNotThrow(() ->
                new Player(null, createClanUser((byte) 0), (byte) 0, true, (short) 0, (short) 0, new byte[8], baseAbilities, shortArray)
        );
        player.updateXp(10, false);
        assertEquals(20, player.getAllXpUp());
    }

    @Test
    void getClanItemsHandlesNullAndExpiredItemsSafely() {
        ClanItemJson expired = new ClanItemJson();
        expired.setId((byte) 1);
        expired.setTime(LocalDateTime.now().minusMinutes(5));

        ClanItemJson active = new ClanItemJson();
        active.setId((byte) 15);
        active.setTime(LocalDateTime.now().plusHours(2));

        StubClanDAO dao = new StubClanDAO();
        dao.items = null;
        ClanService service = new ClanService(dao, null, null);

        boolean[] fromNull = service.getClanItems((short) 1);
        assertEquals(16, fromNull.length);
        assertFalse(fromNull[0]);

        dao.items = new ClanItemJson[]{expired, active};
        boolean[] result = service.getClanItems((short) 1);
        assertFalse(result[0], "Expired item must be false");
        assertTrue(result[14], "Active item 15 must map to index 14");
    }

    @Test
    void purchaseClanItemValidatesAtomicallyAndDoesNotCorruptPersonalContribution() {
        StubClanDAO dao = new StubClanDAO();
        dao.level = 2;
        dao.xu = 15000;
        dao.luong = 5;
        dao.items = new ClanItemJson[0];

        StubHikariManager txManager = new StubHikariManager();
        ClanService service = new ClanService(dao, txManager, null);

        ClanItemShop levelTooHigh = new ClanItemShop((byte) 4, (byte) 4, "+5% Phòng thủ", (byte) 2, (byte) 1, 14000, 7);
        assertEquals(ClanService.PurchaseClanItemResult.LEVEL_INSUFFICIENT,
                service.purchaseClanItem((short) 1, 42, levelTooHigh, true));
        assertEquals(15000, dao.xu, "Failed level check must not deduct xu");

        ClanItemShop tooExpensive = new ClanItemShop((byte) 2, (byte) 2, "+5% May mắn", (byte) 2, (byte) 1, 20000, 10);
        assertEquals(ClanService.PurchaseClanItemResult.NOT_ENOUGH_XU,
                service.purchaseClanItem((short) 1, 42, tooExpensive, true));
        assertEquals(ClanService.PurchaseClanItemResult.NOT_ENOUGH_LUONG,
                service.purchaseClanItem((short) 1, 42, tooExpensive, false));

        ClanItemShop affordable = new ClanItemShop((byte) 2, (byte) 2, "+5% May mắn", (byte) 2, (byte) 1, 10000, 5);
        assertEquals(ClanService.PurchaseClanItemResult.SUCCESS,
                service.purchaseClanItem((short) 1, 42, affordable, true));
        assertEquals(5000, dao.xu, "Xu must be deducted");
        assertEquals(1, dao.items.length, "Purchased item must be persisted");
        assertEquals(2, dao.items[0].getId());
        assertEquals(0, dao.gopContributeCalls, "Purchasing clan item must not subtract personal contribution totals");
        assertEquals(1, dao.purchaseLogs.size(), "Purchase log must be recorded");

        // Second purchase with only 5000 xu remaining must fail cleanly
        assertEquals(ClanService.PurchaseClanItemResult.NOT_ENOUGH_XU,
                service.purchaseClanItem((short) 1, 42, affordable, true));
        assertEquals(5000, dao.xu);
    }

    @Test
    void updateXpAndCupAvoidOverflowAndNegativePoints() {
        StubClanDAO dao = new StubClanDAO();
        dao.xp = GameConstants.MAX_XP - 5;
        dao.cup = 5;

        ClanService service = new ClanService(dao, null, null);
        service.updateXp((short) 1, 7, 1000);
        assertEquals(GameConstants.MAX_XP, dao.xp, "Clan XP must clamp to MAX_XP without 32-bit overflow");
        assertEquals(1000, dao.memberPointsAdded);

        // Negative cup clamps to 0 and does NOT deduct member clan_point
        service.updateCup((short) 1, 7, -20);
        assertEquals(0, dao.cup, "Clan cup must not go below 0");
        assertEquals(1000, dao.memberPointsAdded, "Negative cup must not deduct clan_point");

        // Positive cup adds cup*2 to member clan_point
        service.updateCup((short) 1, 7, 15);
        assertEquals(15, dao.cup);
        assertEquals(1030, dao.memberPointsAdded);
    }

    @Test
    void getStringNumberFormatsNegativeValues() {
        assertEquals("-40k", Utils.getStringNumber(-40000));
        assertEquals("10k", Utils.getStringNumber(10000));
    }

    private static class StubHikariManager extends HikariCPManager {
        StubHikariManager() {
            super();
        }

        @Override
        public boolean transaction(TransactionConsumer transactionConsumer) {
            try {
                transactionConsumer.accept(null);
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }

    private static class StubClanDAO extends ClanDAO {
        int level = 1;
        int xu = 0;
        int luong = 0;
        int xp = 0;
        int cup = 0;
        int memberPointsAdded = 0;
        int gopContributeCalls = 0;
        ClanItemJson[] items = new ClanItemJson[0];
        List<String> purchaseLogs = new ArrayList<>();

        StubClanDAO() {
            super(null);
        }

        @Override
        public int getXp(short clanId) {
            return xp;
        }

        @Override
        public int getCup(short clanId) {
            return cup;
        }

        @Override
        public ClanItemJson[] getClanItems(short clanId) {
            return items;
        }

        @Override
        public ClanPurchaseSnapshot getClanPurchaseSnapshotForUpdate(Connection connection, short clanId) {
            return new ClanPurchaseSnapshot(level, xu, luong, items);
        }

        @Override
        public void updateXu(Connection connection, short clanId, int delta) {
            xu += delta;
        }

        @Override
        public void updateLuong(Connection connection, short clanId, int delta) {
            luong += delta;
        }

        @Override
        public void recordClanPurchaseLog(Connection connection, String txtContribute, int userId) {
            purchaseLogs.add(txtContribute);
        }

        @Override
        public void gopClanContribute(Connection connection, String txtContribute, int userId, int xu, int luong) throws SQLException {
            gopContributeCalls++;
        }

        @Override
        public void updateClanItems(Connection connection, short clanId, ClanItemJson[] updatedItems) {
            this.items = updatedItems;
        }

        @Override
        public void updateXp(short clanId, int userId, int newXp, int newLevel) {
            this.xp = newXp;
            this.level = newLevel;
        }

        @Override
        public void updateCup(short clanId, int userId, int newCup) {
            this.cup = newCup;
        }

        @Override
        public void updateClanMemberPoints(short clanId, int userId, int point) {
            this.memberPointsAdded += point;
        }
    }
}
