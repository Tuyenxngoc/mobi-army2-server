package com.teamobi.mobiarmy2.service;

import com.teamobi.mobiarmy2.entity.User;
import com.teamobi.mobiarmy2.network.Session;
import com.teamobi.mobiarmy2.server.ServerManager;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Periodically persists online {@link User} instances that have unsaved mutations ({@link User#isDirty()}).
 * Idle users incur zero database writes.
 */
@Slf4j
public class UserAutoSaveService {
    private final Supplier<Collection<User>> onlineUsersSupplier;
    private final UserPersistenceService userPersistenceService;
    private final ScheduledExecutorService scheduler;
    private ScheduledFuture<?> autoSaveTask;

    public UserAutoSaveService(ServerManager serverManager, UserPersistenceService userPersistenceService) {
        this(() -> {
            List<User> users = new ArrayList<>();
            for (Session session : serverManager.getSessions()) {
                if (session != null && session.getUser() != null) {
                    users.add(session.getUser());
                }
            }
            return users;
        }, userPersistenceService);
    }

    UserAutoSaveService(Supplier<Collection<User>> onlineUsersSupplier, UserPersistenceService userPersistenceService) {
        this.onlineUsersSupplier = onlineUsersSupplier;
        this.userPersistenceService = userPersistenceService;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "user-autosave");
            t.setDaemon(true);
            return t;
        });
    }

    public synchronized void start(int intervalSeconds) {
        if (intervalSeconds <= 0) {
            log.info("UserAutoSaveService disabled (interval={}s).", intervalSeconds);
            return;
        }
        if (autoSaveTask != null && !autoSaveTask.isCancelled()) {
            return;
        }
        autoSaveTask = scheduler.scheduleWithFixedDelay(
                this::runAutoSaveCycle,
                intervalSeconds,
                intervalSeconds,
                TimeUnit.SECONDS);
        log.info("UserAutoSaveService started (interval={}s).", intervalSeconds);
    }

    public int saveDirtyUsers() {
        int savedCount = 0;
        for (User user : onlineUsersSupplier.get()) {
            if (user == null || user.isBot() || !user.isLogged() || !user.isDirty()) {
                continue;
            }
            try {
                if (userPersistenceService.saveIfDirty(user)) {
                    savedCount++;
                }
            } catch (Exception e) {
                log.error("Autosave failed for userId={}: {}", user.getUserId(), e.getMessage(), e);
            }
        }
        return savedCount;
    }

    private void runAutoSaveCycle() {
        int savedCount = saveDirtyUsers();
        if (savedCount > 0) {
            log.info("Autosaved {} dirty online user(s).", savedCount);
        }
    }

    public synchronized void shutdown() {
        if (autoSaveTask != null) {
            autoSaveTask.cancel(false);
            autoSaveTask = null;
        }
        scheduler.shutdownNow();
    }
}
