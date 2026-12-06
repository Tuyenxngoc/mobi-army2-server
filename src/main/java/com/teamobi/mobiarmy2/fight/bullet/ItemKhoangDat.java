package com.teamobi.mobiarmy2.fight.bullet;

import com.teamobi.mobiarmy2.fight.Bullet;
import com.teamobi.mobiarmy2.fight.BulletManager;
import com.teamobi.mobiarmy2.fight.FightMapManager;
import com.teamobi.mobiarmy2.fight.Player;
import com.teamobi.mobiarmy2.fight.Point;

public class ItemKhoangDat extends Bullet {
    private final int maxFrame;

    public ItemKhoangDat(BulletManager bulletManager, Player player, byte force) {
        super(bulletManager, (byte) 30, 0, player, player.getX(), player.getY() + 8, 0, 2, 0, 0);
        this.maxFrame = Math.max(1, force * 2);
        this.canSuperType = false;
    }

    @Override
    public void update() {
        frame++;

        trajectory.add(new Point(x, y));

        // Client (Bullet.holeBulletUpdate) cộng y += 2 trước khi kiểm tra isLand(x, y) và đục tâm (x, y - 5)
        short checkY = (short) (y + 2);
        FightMapManager map = bulletManager.getFightMapManager();
        if (map.isCollision(x, checkY)) {
            bulletManager.handleCollision(x, (short) (checkY - 5), this);
        }

        if (checkY > map.getHeight() + 100 || frame >= maxFrame) {
            isCollected = true;
            return;
        }

        y += vy;
    }
}