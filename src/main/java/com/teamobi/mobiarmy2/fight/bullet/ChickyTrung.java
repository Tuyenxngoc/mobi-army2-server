package com.teamobi.mobiarmy2.fight.bullet;

import com.teamobi.mobiarmy2.fight.Bullet;
import com.teamobi.mobiarmy2.fight.BulletManager;
import com.teamobi.mobiarmy2.fight.Player;
import com.teamobi.mobiarmy2.fight.Point;

public class ChickyTrung extends Bullet {
    public ChickyTrung(BulletManager bulletManager, byte bullId, int damage, Player player, int x, int y, int vx, int vy, int msg, int g100) {
        super(bulletManager, bullId, damage, player, x, y, vx, vy, msg, g100);
        this.canSuperType = false;
    }

    @Override
    public void update() {
        if (frame == 0) {
            // Kiểm tra va chạm trên đoạn rơi 8px đầu tiên trước khi dịch y để không xuyên đất mỏng/mục tiêu sát dưới
            short[] collisionResult = bulletManager.getCollisionPoint(this, x, y, x, (short) (y + 8), canPassThroughPlayers, canPassThroughMap);
            if (collisionResult != null) {
                isCollected = true;
                x = collisionResult[0];
                y = collisionResult[1];
                trajectory.add(new Point(x, y));
                trajectory.add(new Point(x, y));
                if (canCollide) {
                    bulletManager.handleCollision(x, y, this);
                }
                return;
            }
            y += 8;
        }
        super.update();
    }
}
