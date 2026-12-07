package com.teamobi.mobiarmy2.fight.bullet;

import com.teamobi.mobiarmy2.fight.Bullet;
import com.teamobi.mobiarmy2.fight.BulletManager;
import com.teamobi.mobiarmy2.fight.Player;

public class ChickyBullet extends Bullet {
    private final byte force2;
    private final int eggBaseDamage;

    public ChickyBullet(BulletManager bulletManager, int damage, int eggDamage, Player player, int x, int y, int vx, int vy, byte force2) {
        super(bulletManager, (byte) 19, damage, player, x, y, vx, vy, 20, 50);
        this.force2 = force2;
        this.eggBaseDamage = eggDamage;
        this.canSuperType = false;
    }

    @Override
    public void update() {
        super.update();
        // Chủ đích không chặn !isCollected: cho phép đạn mẹ và trứng có thể thả & nổ cùng lúc đúng frame force2
        if (force2 == frame) {
            bulletManager.addBullet(new ChickyTrung(bulletManager, (byte) 20, eggBaseDamage, player, x, y, 0, 0, 10, 30));
        }
    }
}