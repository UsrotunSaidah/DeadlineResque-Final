package com.deadlinerescue.model;

/** Validated Pomodoro durations, expressed in minutes. */
public final class TimerSettings {
    public enum Mode {
        POMODORO("Pomodoro Timer"),
        CUSTOM("Custom Timer");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final Mode mode;
    private final int focusMinutes;
    private final int shortBreakMinutes;
    private final int longBreakMinutes;
    private final int sessionsBeforeLongBreak;

    public TimerSettings() {
        this(Mode.POMODORO, 25, 5, 15, 4);
    }

    public TimerSettings(int focusMinutes, int shortBreakMinutes, int longBreakMinutes,
            int sessionsBeforeLongBreak) {
        this(Mode.POMODORO, focusMinutes, shortBreakMinutes, longBreakMinutes, sessionsBeforeLongBreak);
    }

    public TimerSettings(Mode mode, int focusMinutes, int shortBreakMinutes, int longBreakMinutes,
            int sessionsBeforeLongBreak) {
        if (mode == null) {
            throw new IllegalArgumentException("Timer mode must be selected.");
        }
        this.mode = mode;
        this.focusMinutes = requireRange("Focus duration", focusMinutes, 1, 1440);
        this.shortBreakMinutes = requireRange("Short break duration", shortBreakMinutes, 1, 60);
        this.longBreakMinutes = requireRange("Long break duration", longBreakMinutes, 1, 1440);
        this.sessionsBeforeLongBreak =
                requireRange("Sessions before long break", sessionsBeforeLongBreak, 1, 12);
    }

    public Mode getMode() {
        return mode;
    }

    public int getFocusMinutes() {
        return focusMinutes;
    }

    public int getEffectiveFocusMinutes() {
        return mode == Mode.POMODORO ? 25 : focusMinutes;
    }

    public int getShortBreakMinutes() {
        return shortBreakMinutes;
    }

    public int getEffectiveShortBreakMinutes() {
        return mode == Mode.CUSTOM ? shortBreakMinutes : 5;
    }

    public int getLongBreakMinutes() {
        return longBreakMinutes;
    }

    public int getEffectiveLongBreakMinutes() {
        return mode == Mode.CUSTOM ? longBreakMinutes : 15;
    }

    public int getSessionsBeforeLongBreak() {
        return sessionsBeforeLongBreak;
    }

    public int getEffectiveSessionsBeforeLongBreak() {
        return mode == Mode.CUSTOM ? sessionsBeforeLongBreak : 4;
    }

    private static int requireRange(String name, int value, int minimum, int maximum) {
        if (value < minimum || value > maximum) {
            throw new IllegalArgumentException(name + " must be between " + minimum + " and " + maximum + ".");
        }
        return value;
    }
}
