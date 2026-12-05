package com.teamobi.mobiarmy2.fight.aim;

/**
 * Kiểm tra một tọa độ (x, y) có bị địa hình chặn hay không.
 */
@FunctionalInterface
public interface TerrainCollider {
    boolean isBlocked(int x, int y);
}
