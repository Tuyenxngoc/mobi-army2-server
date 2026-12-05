package com.teamobi.mobiarmy2.fight.aim;

/**
 * Kết quả mô phỏng một phát bắn đơn lẻ (hỗ trợ đếm số tia trúng với đạn nhiều tia).
 */
public record SimResult(
        boolean hit,
        boolean blockedByTerrain,
        int frames,
        int hitX,
        int hitY,
        int minDistSq,
        int hitCount) {

    public SimResult(boolean hit, boolean blockedByTerrain, int frames, int hitX, int hitY, int minDistSq) {
        this(hit, blockedByTerrain, frames, hitX, hitY, minDistSq, hit ? 1 : 0);
    }
}
