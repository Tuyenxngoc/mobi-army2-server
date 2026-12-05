package com.teamobi.mobiarmy2.fight.bot;

import com.teamobi.mobiarmy2.entity.User;
import com.teamobi.mobiarmy2.fight.FightWait;
import com.teamobi.mobiarmy2.fight.aim.AimDifficulty;

import java.io.IOException;

/**
 * Xử lý lệnh chat {@code /bot} trong phòng chờ ({@link FightWait}) để chủ phòng thêm hoặc xóa Bot.
 *
 * <p>Cú pháp:
 * <ul>
 *   <li>{@code /bot} — thêm 1 Bot độ khó {@code MEDIUM}, nhân vật ngẫu nhiên</li>
 *   <li>{@code /bot easy|medium|hard|exact} — thêm 1 Bot với độ khó chỉ định</li>
 *   <li>{@code /bot 3} hoặc {@code /bot hard 3} — thêm nhiều Bot</li>
 *   <li>{@code /bot chicky} hoặc {@code /bot hard tazran} — chọn nhân vật cụ thể cho Bot</li>
 *   <li>{@code /bot clear} — đuổi toàn bộ Bot khỏi phòng</li>
 * </ul>
 */
public final class BotCommandHandler {

    private BotCommandHandler() {
    }

    public static boolean tryHandle(int userId, String message, FightWait fw) {
        if (fw == null || message == null) {
            return false;
        }
        String trimmed = message.trim();
        if (!trimmed.equalsIgnoreCase("/bot") && !trimmed.toLowerCase().startsWith("/bot ")) {
            return false;
        }

        if (fw.isStarted()) {
            fw.chatMessage(userId, "[BOT] Chi dung lenh /bot trong phong cho.");
            return true;
        }

        User owner = fw.getRoomOwner();
        if (owner == null || owner.getUserId() != userId) {
            fw.chatMessage(userId, "[BOT] Chi chu phong moi duoc goi Bot.");
            return true;
        }

        if (fw.getRoomType() == 6) {
            fw.chatMessage(userId, "[BOT] Khong ho tro Bot trong phong Dau Doi (Clan).");
            return true;
        }

        String[] parts = trimmed.split("\\s+");
        if (parts.length >= 2 && "clear".equalsIgnoreCase(parts[1])) {
            int removed = fw.removeAllBots();
            fw.chatMessage(userId, "[BOT] Da xoa " + removed + " Bot.");
            return true;
        }

        AimDifficulty difficulty = AimDifficulty.MEDIUM;
        int count = 1;
        int forcedChar = -1;

        for (int i = 1; i < parts.length; i++) {
            String token = parts[i];
            AimDifficulty parsedDiff = parseDifficulty(token);
            if (parsedDiff != null) {
                difficulty = parsedDiff;
                continue;
            }
            int charId = BotFactory.parseCharacterId(token);
            if (charId >= 0) {
                forcedChar = charId;
                continue;
            }
            if (token.matches("\\d+")) {
                count = Math.max(1, Math.min(7, Integer.parseInt(token)));
            }
        }

        int targetLevel = Math.max(1, owner.getCurrentLevel());
        int added = 0;
        for (int i = 0; i < count; i++) {
            if (fw.getNumPlayers() >= fw.getMaxSetPlayers()) {
                break;
            }
            User bot = (forcedChar >= 0)
                    ? BotFactory.createBot(targetLevel, difficulty, forcedChar)
                    : BotFactory.createBot(targetLevel, difficulty);
            try {
                if (fw.addBot(bot)) {
                    added++;
                } else {
                    break;
                }
            } catch (IOException e) {
                break;
            }
        }

        if (added > 0) {
            fw.chatMessage(userId, "[BOT] Da them " + added + " Bot (" + difficulty.name() + ").");
        } else {
            fw.chatMessage(userId, "[BOT] Phong da day, khong the them Bot.");
        }
        return true;
    }

    private static AimDifficulty parseDifficulty(String token) {
        return switch (token.toLowerCase()) {
            case "easy", "de" -> AimDifficulty.EASY;
            case "medium", "med", "thuong" -> AimDifficulty.MEDIUM;
            case "hard", "kho" -> AimDifficulty.HARD;
            case "exact", "pro", "chuan" -> AimDifficulty.EXACT;
            default -> null;
        };
    }
}
