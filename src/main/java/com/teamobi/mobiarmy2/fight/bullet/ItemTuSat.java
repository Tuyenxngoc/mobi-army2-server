package com.teamobi.mobiarmy2.fight.bullet;

import com.teamobi.mobiarmy2.fight.Bullet;
import com.teamobi.mobiarmy2.fight.BulletManager;
import com.teamobi.mobiarmy2.fight.Player;
import com.teamobi.mobiarmy2.fight.Point;

// Item tự sát
public class ItemTuSat extends Bullet {

    public ItemTuSat(BulletManager bulletManager, int damage, Player player) {
        super(bulletManager, (byte) 50, damage, player, player.getX(), player.getY() - 12, 0, 0, 0, 0);
    }

    @Override
    public void update() {
        isCollected = true;
        trajectory.add(new Point(x, y));
        trajectory.add(new Point(x, y));
        // Chủ đích: gây sát thương nổ bình thường lên cả người dùng (không ép die()), nếu đủ máu/thủ/vô hình vẫn sống
        bulletManager.handleCollision(x, y, this);
    }
}