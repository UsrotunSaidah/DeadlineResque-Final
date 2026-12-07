package com.deadlinerescue.controller;

import javax.swing.Timer;

/** Swing event-thread countdown with pause/resume and monotonic timekeeping. */
public final class PomodoroTimer {
    private final Timer swingTimer;
    private final Runnable completion;
    private Runnable tickListener = () -> { };
    private long durationMillis;
    private long remainingMillis;
    private long deadlineNanos;
    private boolean running;

    public PomodoroTimer(int initialMinutes, Runnable completion) {
        if (initialMinutes <= 0) {
            throw new IllegalArgumentException("Timer duration must be greater than zero.");
        }
        durationMillis = initialMinutes * 60_000L;
        remainingMillis = durationMillis;
        this.completion = completion;
        swingTimer = new Timer(200, event -> updateCountdown());
        swingTimer.setCoalesce(true);
    }

    public void setTickListener(Runnable tickListener) {
        this.tickListener = tickListener == null ? () -> { } : tickListener;
    }

    public void start() {
        if (running) {
            throw new IllegalStateException("The timer is already running.");
        }
        if (remainingMillis <= 0) {
            throw new IllegalStateException("Reset the timer before starting it again.");
        }
        running = true;
        deadlineNanos = System.nanoTime() + remainingMillis * 1_000_000L;
        swingTimer.start();
        tickListener.run();
    }

    public void pause() {
        if (!running) {
            return;
        }
        updateRemaining();
        running = false;
        swingTimer.stop();
        tickListener.run();
        if (remainingMillis == 0) {
            completion.run();
        }
    }

    public void reset(int minutes) {
        if (minutes <= 0) {
            throw new IllegalArgumentException("Timer duration must be greater than zero.");
        }
        running = false;
        swingTimer.stop();
        durationMillis = minutes * 60_000L;
        remainingMillis = durationMillis;
        tickListener.run();
    }

    public int getRemainingSeconds() {
        if (running) {
            updateRemaining();
        }
        return (int) Math.ceil(remainingMillis / 1000.0);
    }

    public double getRemainingFraction() {
        if (running) {
            updateRemaining();
        }
        return durationMillis == 0 ? 0 : remainingMillis / (double) durationMillis;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isPaused() {
        return !running && remainingMillis < durationMillis && remainingMillis > 0;
    }

    private void updateCountdown() {
        if (!running) {
            return;
        }
        updateRemaining();
        tickListener.run();
        if (remainingMillis == 0) {
            running = false;
            swingTimer.stop();
            completion.run();
        }
    }

    private void updateRemaining() {
        remainingMillis = Math.max(0, (deadlineNanos - System.nanoTime()) / 1_000_000L);
        assert remainingMillis <= durationMillis : "Remaining time exceeds timer duration.";
    }
}
