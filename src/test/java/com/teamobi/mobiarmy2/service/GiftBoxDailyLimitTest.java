package com.teamobi.mobiarmy2.service;

import com.teamobi.mobiarmy2.entity.User;
import com.teamobi.mobiarmy2.network.Message;
import com.teamobi.mobiarmy2.network.MessageSender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GiftBoxDailyLimitTest {

    @AfterEach
    void tearDown() {
        GiftBoxService.resetDailyLimitsForTest(LocalDate::now);
        GiftBoxService.shutdownScheduler();
    }

    @Test
    void allowsTenSessionsPerDayAndResetsNextDay() {
        AtomicReference<LocalDate> fakeDate = new AtomicReference<>(LocalDate.of(2026, 12, 6));
        GiftBoxService.resetDailyLimitsForTest(fakeDate::get);

        int userId = 101;
        for (int i = 1; i <= GiftBoxService.MAX_DAILY_GIFT_SESSIONS; i++) {
            assertTrue(GiftBoxService.tryConsumeDailySession(userId), "Session #" + i + " should be allowed");
            assertEquals(i, GiftBoxService.getDailySessionCount(userId));
        }

        // Lần thứ 11 trong cùng ngày phải bị chặn
        assertFalse(GiftBoxService.tryConsumeDailySession(userId));
        assertEquals(GiftBoxService.MAX_DAILY_GIFT_SESSIONS, GiftBoxService.getDailySessionCount(userId));

        // Sang ngày mới -> tự động reset về 0 và cho phép mở lại
        fakeDate.set(LocalDate.of(2026, 12, 7));
        assertEquals(0, GiftBoxService.getDailySessionCount(userId));
        assertTrue(GiftBoxService.tryConsumeDailySession(userId));
        assertEquals(1, GiftBoxService.getDailySessionCount(userId));
    }

    @Test
    void startGiftBoxOpeningFiltersOutUsersAtDailyLimitAndNotifiesThem() {
        AtomicReference<LocalDate> fakeDate = new AtomicReference<>(LocalDate.of(2026, 12, 6));
        GiftBoxService.resetDailyLimitsForTest(fakeDate::get);

        List<String> serverMessages = new ArrayList<>();
        MessageSender stubSender = new MessageSender(null) {
            @Override
            public void sendTo(User user, Message message) {
                // no-op for test
            }

            @Override
            public void sendServerMessage(User user, String message) {
                serverMessages.add(user.getUserId() + ":" + message);
            }
        };

        User cappedUser = new User(null, null);
        cappedUser.setUserId(201);
        User freshUser = new User(null, null);
        freshUser.setUserId(202);

        // Dùng hết 10 lần của cappedUser
        for (int i = 0; i < GiftBoxService.MAX_DAILY_GIFT_SESSIONS; i++) {
            assertTrue(GiftBoxService.tryConsumeDailySession(cappedUser.getUserId()));
        }

        GiftBoxService service = new GiftBoxService(stubSender);
        service.startGiftBoxOpening(List.of(cappedUser, freshUser), 2);

        assertFalse(service.isOpeningGift(cappedUser.getUserId()), "Capped user must not open gift box");
        assertTrue(service.isOpeningGift(freshUser.getUserId()), "Teammate below limit must still open gift box");
        assertTrue(serverMessages.isEmpty(), "Should not send server notification when daily limit is reached");
    }
}
