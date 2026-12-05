package com.teamobi.mobiarmy2.fight.bullet;

import com.teamobi.mobiarmy2.fight.Bullet;
import com.teamobi.mobiarmy2.fight.BulletManager;
import com.teamobi.mobiarmy2.fight.FightMapManager;
import com.teamobi.mobiarmy2.fight.Player;
import com.teamobi.mobiarmy2.fight.Point;

public class ItemXuyenDat extends Bullet {
    private final int maxFrames;

    public ItemXuyenDat(BulletManager bulletManager, int damage, Player player, int x, int y, int vx, int vy, byte force) {
        super(bulletManager, (byte) 25, damage, player, x, y, vx, vy, 0, -50);
        // Thời gian tồn tại tỉ lệ với lực bắn (khớp công thức force / 2 của bản gốc)
        this.maxFrames = Math.max(1, force / 2);
        this.canPassThroughMap = true;
        this.canPassThroughPlayers = false;
        this.canSuperType = false;
    }

    @Override
    public void update() {
        frame++;
        short preX = x;
        short preY = y;
        x += vx;
        y += vy;

        // Xuyên địa hình nhưng vẫn dừng và kích nổ khi chạm người chơi
        short[] collisionResult = bulletManager.getCollisionPoint(this, preX, preY, x, y, canPassThroughPlayers, canPassThroughMap);
        if (collisionResult != null) {
            isCollected = true;
            x = collisionResult[0];
            y = collisionResult[1];
            trajectory.add(new Point(x, y));
            if (canCollide) {
                bulletManager.handleCollision(x, y, this);
            }
            return;
        }

        trajectory.add(new Point(x, y));

        FightMapManager map = bulletManager.getFightMapManager();
        if (x < -100 || x > map.getWidth() + 100 || y > map.getHeight() + 200) {
            trajectory.add(new Point(x, y));
            isCollected = true;
            return;
        }

        if (frame >= maxFrames) {
            trajectory.add(new Point(x, y));
            isCollected = true;
            return;
        }

        updateAcceleration();
        applyGravityFieldEffect();
    }
}
