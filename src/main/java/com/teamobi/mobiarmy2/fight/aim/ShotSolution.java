package com.teamobi.mobiarmy2.fight.aim;

/**
 * Kết quả tìm được gồm góc, lực (và lực phụ force2 cho đạn 2 lực như Chicky/Apache),
 * số frame bay, tọa độ va chạm thực tế và số tia trúng mục tiêu ({@code hitCount}).
 */
public record ShotSolution(
        int angle,
        int force,
        int force2,
        int framesToHit,
        int hitX,
        int hitY,
        int hitCount) {

    public ShotSolution(int angle, int force, int framesToHit, int hitX, int hitY) {
        this(angle, force, 0, framesToHit, hitX, hitY, 1);
    }

    public ShotSolution(int angle, int force, int force2, int framesToHit, int hitX, int hitY) {
        this(angle, force, force2, framesToHit, hitX, hitY, 1);
    }
}
