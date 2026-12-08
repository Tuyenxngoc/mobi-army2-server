package com.teamobi.mobiarmy2.fight;

import com.teamobi.mobiarmy2.entity.User;
import com.teamobi.mobiarmy2.fight.boss.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Kill XP of each boss, ranked by difficulty (base XP × 5).
 */
class BossKillXpTest {

    private final FightManager fm = new FightManager(null, null, null);
    private final short x = 100;
    private final short y = 100;

    @Test
    void killXpFollowsBossDifficulty() {
        assertEquals(10, new SmallBoom(fm, x, y, 1000).getXpExist());
        assertEquals(15, new BigBoom(fm, x, y, 1500).getXpExist());
        assertEquals(20, new RobotSpider(fm, x, y, 1500).getXpExist());
        assertEquals(20, new Balloon(fm, x, y).getXpExist());
        assertEquals(20, new BalloonGun(fm, x, y, 2000).getXpExist());
        assertEquals(20, new BalloonGunBig(fm, x, y, 2500).getXpExist());
        assertEquals(20, new BalloonFanBack(fm, x, y, 1000).getXpExist());
        assertEquals(20, new BalloonEye(fm, x, y, 1000).getXpExist());
        assertEquals(25, new Ghost(fm, x, y, 1800).getXpExist());
        assertEquals(25, new Ghost2(fm, x, y, 1800).getXpExist());
        assertEquals(30, new Robot(fm, x, y, 3700).getXpExist());
        assertEquals(30, new VenomousSpider(fm, x, y, 3800).getXpExist());
        assertEquals(35, new UFO(fm, x, y, 4500).getXpExist());
        assertEquals(75, new TRex(fm, x, y, 15000).getXpExist());
    }

    @Test
    void nonCombatBossesGiveNoXp() {
        assertEquals(0, new UFOPet(fm, null, x, y).getXpExist());
        assertEquals(0, new GiftBox(fm, x, y).getXpExist());
        assertEquals(0, new GiftBoxFalling(fm, x, y).getXpExist());
    }

    @Test
    void killingTRexCreditsKillerWithItsXp() {
        User user = new User(null, null);
        user.setUserId(7);
        Player killer = new Player(fm, (byte) 0, x, y, (short) 24, (short) 24, 1000, 0);
        killer.setUser(user);
        killer.setTeamBlue(true);

        TRex tRex = new TRex(fm, x, y, 15000);
        tRex.setDead(true);
        tRex.onKilledBy(killer);

        assertEquals(75, killer.getXpUp());
    }
}
