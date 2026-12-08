package com.teamobi.mobiarmy2.fight;

import lombok.AccessLevel;
import lombok.Getter;

/**
 * Single source of base damage for bullets created by {@link BulletFactory}.
 *
 * <p>Values are base damage before scaling: the bullet constructor multiplies by the shooter's
 * {@code damagePercent}, and {@link Player#collision} applies distance falloff, luck, clan and super-shot bonuses.
 * Only damage lives here; physics, impact radius and bullet patterns must match the client and stay in code.
 */
@Getter
public enum BulletDamage {
    // Súng nhân vật: khai báo damage thường và Pow, damage x2 tự tính từ damage thường.
    // Boss Robot (14) bắn chung GUNNER, TRIPLE, ROCKET: đổi damage các súng này là đổi luôn boss Robot.
    GUNNER(0, 280, 800),
    AKA(1, 145, 135),
    TRIPLE(2, 100, 120),
    KING_KONG(9, 105, 210),
    ROCKET(10, 107, 270),
    GRANOS(11, 62, 170),
    APACHE(17, 108, 230),
    CHICKY(19, 150, 300),
    CHICKY_EGG(20, 240, 480),
    TAZRAN(21, 340, 800),
    MAGENTA(49, 410, 860),

    // Item: damage cố định, không phụ thuộc nhân vật (sức mạnh người chơi đã có qua damagePercent).
    // Boss dùng chung: Robot (14) bắn ITEM_DIG_BOMB, ITEM_GRENADE; Robot Spider (13) bắn ITEM_SPIDER_WEB, ITEM_LASER.
    // Muốn chỉnh item mà không ảnh hưởng boss thì tách hằng số BOSS_ riêng và tách guard trong BulletFactory.
    ITEM_B52(4, 600),
    ITEM_DIG_BOMB(6, 200),
    ITEM_GRENADE(7, 500),
    ITEM_SPIDER_WEB(8, 300),
    ITEM_LASER(14, 500),
    ITEM_CANNON(16, 200),
    ITEM_MOUSE_BOMB(22, 500),
    ITEM_METEOR(23, 200),
    ITEM_PIERCE(25, 500),
    ITEM_MISSILE(26, 200),
    ITEM_BULLET_RAIN(28, 200),
    ITEM_SUICIDE(50, 1500),
    ITEM_DRILL_2(52, 500),
    ITEM_POISON_SMOKE(55, 150),
    ITEM_SPIDER_WEB_2(56, 300),
    ITEM_TIME_BOMB(57, 600),

    // Boss: damage cố định
    BOSS_SPIDER_SILK(8, 300),
    BOSS_BIG_BOOM(31, 1000),
    BOSS_SMALL_BOOM(32, 100),
    BOSS_SPIDER_SHOT(33, 120),
    BOSS_JUMP(35, 1200),
    BOSS_TREX_ROCKET(37, 570),
    BOSS_TREX_LASER(40, 220),
    BOSS_TREX_WHITE(41, 200),
    BOSS_UFO_LASER(42, 1000),
    BOSS_BALLOON_GUN_BIG(43, 300),
    BOSS_BALLOON_GUN(44, 100),
    BOSS_BALLOON_LASER(45, 500),
    BOSS_VENOMOUS_SPIDER_SHOT(47, 400);

    private final int bullId;
    private final int normalDamage;
    private final int powDamage;
    @Getter(AccessLevel.NONE)
    private final boolean fixed;

    BulletDamage(int bullId, int normalDamage, int powDamage) {
        this.bullId = bullId;
        this.normalDamage = normalDamage;
        this.powDamage = powDamage;
        this.fixed = false;
    }

    BulletDamage(int bullId, int damage) {
        this.bullId = bullId;
        this.normalDamage = damage;
        this.powDamage = damage;
        this.fixed = true;
    }

    /**
     * Base damage of an item or boss bullet, which does not vary with Pow or double shot.
     */
    public int damage() {
        return normalDamage;
    }

    /**
     * Base damage for one shot, picking Pow first, then double shot, then normal.
     */
    public int damage(boolean usePow, boolean doubleShot) {
        if (usePow) {
            return powDamage;
        }
        return doubleShot ? doubleShotDamage() : normalDamage;
    }

    /**
     * Damage per bullet when the turn fires twice: 75% of normal damage, rounded half up (e.g. 62 → 47).
     * Item and boss entries return their fixed damage unchanged.
     */
    public int doubleShotDamage() {
        return fixed ? normalDamage : (normalDamage * 3 + 2) / 4;
    }
}
