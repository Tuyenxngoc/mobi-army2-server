package com.teamobi.mobiarmy2.fight.bot;

import com.teamobi.mobiarmy2.constant.UserState;
import com.teamobi.mobiarmy2.entity.EquipmentChest;
import com.teamobi.mobiarmy2.entity.User;
import com.teamobi.mobiarmy2.fight.aim.AimDifficulty;
import com.teamobi.mobiarmy2.util.RandomUtil;

import java.util.Collections;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tạo {@link User} ảo cho Bot với đầy đủ cấu trúc dữ liệu để tương thích 100%
 * với {@link com.teamobi.mobiarmy2.fight.FightWait} và {@link com.teamobi.mobiarmy2.fight.FightManager}.
 */
public final class BotFactory {

    private static final int PLAYABLE_CHARACTER_COUNT = 10;
    private static final int BOT_VIRTUAL_XU = 10_000_000;
    /** Bắt đầu từ -10000 giảm dần để không bao giờ trùng userId thật (> 0), slot trống (-1) hay bossId (-10..). */
    private static final AtomicInteger NEXT_BOT_ID = new AtomicInteger(-10_000);

    private static final String[] BOT_NAMES = {
            "Bot_Gunner", "Bot_Aka", "Bot_3Tia", "Bot_KingKong", "Bot_Rocket",
            "Bot_Granos", "Bot_Chicky", "Bot_Tazran", "Bot_Apache", "Bot_Magenta"
    };

    private BotFactory() {
    }

    /**
     * Tạo một Bot với nhân vật ngẫu nhiên (0..9) và chỉ số cân bằng theo {@code targetLevel}.
     */
    public static User createBot(int targetLevel, AimDifficulty difficulty) {
        int characterId = RandomUtil.nextInt(PLAYABLE_CHARACTER_COUNT);
        return createBot(targetLevel, difficulty, characterId);
    }

    /**
     * Tạo một Bot với nhân vật chỉ định ({@code characterId} 0..9).
     */
    public static User createBot(int targetLevel, AimDifficulty difficulty, int characterId) {
        int clampedChar = Math.max(0, Math.min(PLAYABLE_CHARACTER_COUNT - 1, characterId));
        int clampedLevel = Math.max(1, Math.min(255, targetLevel));
        AimDifficulty resolvedDiff = (difficulty != null) ? difficulty : AimDifficulty.MEDIUM;

        int botId = NEXT_BOT_ID.getAndDecrement();
        int suffix = Math.abs(botId % 100);

        User bot = new User(null, null);
        bot.setBot(true);
        bot.setBotDifficulty(resolvedDiff);
        bot.setUserId(botId);
        bot.setUsername(BOT_NAMES[clampedChar] + suffix);
        bot.setState(UserState.WAITING);
        bot.setClanId((short) 0);
        bot.setXu(BOT_VIRTUAL_XU);
        bot.setLuong(0);
        bot.setCup(1000);
        bot.setActiveCharacterId((byte) clampedChar);

        int[] levels = new int[PLAYABLE_CHARACTER_COUNT];
        int[] xps = new int[PLAYABLE_CHARACTER_COUNT];
        int[] points = new int[PLAYABLE_CHARACTER_COUNT];
        boolean[] owned = new boolean[PLAYABLE_CHARACTER_COUNT];
        short[][] addedPoints = new short[PLAYABLE_CHARACTER_COUNT][5];
        int[][] equipData = new int[PLAYABLE_CHARACTER_COUNT][5];
        EquipmentChest[][] characterEquips = new EquipmentChest[PLAYABLE_CHARACTER_COUNT][6];

        // Phân bổ điểm tương đương người chơi ở targetLevel (mỗi level ~3 điểm)
        int totalPoints = Math.max(0, (clampedLevel - 1) * 3);
        short hpPts = (short) (totalPoints * 35 / 100);
        short dmgPts = (short) (totalPoints * 35 / 100);
        short defPts = (short) (totalPoints * 15 / 100);
        short luckPts = (short) (totalPoints - hpPts - dmgPts - defPts);

        for (int i = 0; i < PLAYABLE_CHARACTER_COUNT; i++) {
            levels[i] = clampedLevel;
            owned[i] = true;
            addedPoints[i] = new short[]{hpPts, dmgPts, (short) (10 + defPts), (short) (10 + luckPts), 10};
        }

        bot.setLevels(levels);
        bot.setXps(xps);
        bot.setPoints(points);
        bot.setOwnedCharacters(owned);
        bot.setAddedPoints(addedPoints);
        bot.setEquipData(equipData);
        bot.setCharacterEquips(characterEquips);
        bot.setFightItems(new byte[36]);
        bot.setMission(new int[20]);
        bot.setMissionLevel(new byte[20]);
        bot.setFriends(Collections.emptySet());
        bot.setSpecialItemChest(new HashMap<>());
        bot.setEquipmentChest(new HashMap<>());

        return bot;
    }

    /**
     * Chuyển tên nhân vật (từ lệnh chat) thành {@code characterId} (0..9), trả về -1 nếu không khớp.
     */
    public static int parseCharacterId(String token) {
        if (token == null) {
            return -1;
        }
        return switch (token.toLowerCase()) {
            case "gunner" -> 0;
            case "aka" -> 1;
            case "3tia", "protongun" -> 2;
            case "kingkong", "kk" -> 3;
            case "rocket" -> 4;
            case "granos" -> 5;
            case "chicky" -> 6;
            case "tazran", "tazan" -> 7;
            case "apache", "apa" -> 8;
            case "magenta" -> 9;
            default -> -1;
        };
    }
}
