package com.teamobi.mobiarmy2.fight.aim;

/**
 * Mức độ AI cho Bot/Boss: EXACT bắn chuẩn 100%, các mức khác thêm sai số tự nhiên.
 */
public enum AimDifficulty {
    EASY(4, 3),
    MEDIUM(2, 2),
    HARD(1, 1),
    EXACT(0, 0);

    public final int maxAngleNoise;
    public final int maxForceNoise;

    AimDifficulty(int maxAngleNoise, int maxForceNoise) {
        this.maxAngleNoise = maxAngleNoise;
        this.maxForceNoise = maxForceNoise;
    }
}
