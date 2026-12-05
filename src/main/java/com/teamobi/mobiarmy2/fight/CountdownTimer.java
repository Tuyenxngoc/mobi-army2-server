package com.teamobi.mobiarmy2.fight;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * One-shot countdown timer backed by a shared daemon scheduler.
 * Safe against stale callbacks when {@link #stop()} or {@link #reset()} is called concurrently.
 */
public class CountdownTimer {
    private static final ScheduledExecutorService SCHEDULER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "fight-wait-countdown");
        t.setDaemon(true);
        return t;
    });

    private final int countdownTime;
    private final Runnable onTimeUpCallback;
    private ScheduledFuture<?> pending;
    private long generation;

    public CountdownTimer(int countdownTime, Runnable onTimeUpCallback) {
        this.countdownTime = countdownTime;
        this.onTimeUpCallback = onTimeUpCallback;
    }

    public synchronized void start() {
        stop();
        long expected = generation;
        pending = SCHEDULER.schedule(() -> {
            boolean shouldRun;
            synchronized (this) {
                shouldRun = (expected == generation);
                if (shouldRun) {
                    pending = null;
                }
            }
            if (shouldRun && onTimeUpCallback != null) {
                onTimeUpCallback.run();
            }
        }, countdownTime, TimeUnit.SECONDS);
    }

    public synchronized void stop() {
        generation++;
        if (pending != null) {
            pending.cancel(false);
            pending = null;
        }
    }

    public synchronized void reset() {
        start();
    }
}
