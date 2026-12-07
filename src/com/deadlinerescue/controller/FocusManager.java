package com.deadlinerescue.controller;

import com.deadlinerescue.model.FocusSession;
import com.deadlinerescue.model.Task;
import com.deadlinerescue.model.TimerSettings;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.function.Consumer;

/** Coordinates Pomodoro sessions, breaks, settings, and persistent history. */
public final class FocusManager {
    private final TaskController taskController;
    private final FocusController focusController;
    private final FocusHistory history;
    private final Path settingsFile;
    private final Path cycleFile;
    private final PomodoroTimer focusTimer;
    private final PomodoroTimer breakTimer;
    private TimerSettings settings;
    private FocusSession activeSession;
    private Task activeTask;
    private int completedInCycle;
    private boolean longBreakPending;
    private Runnable updateListener = () -> { };
    private Consumer<String> notificationListener = message -> { };

    public FocusManager(TaskController taskController, FocusController focusController) throws IOException {
        this.taskController = taskController;
        this.focusController = focusController;
        Path dataDirectory = Path.of(System.getProperty("user.home"), ".deadline-rescue");
        settingsFile = dataDirectory.resolve("pomodoro-settings.properties");
        cycleFile = dataDirectory.resolve("pomodoro-cycle.properties");
        settings = loadSettings();
        history = new FocusHistory(dataDirectory.resolve("focus-history.properties"));
        focusController.restoreSessions(history.getSessions());
        loadCycleState();
        focusTimer = new PomodoroTimer(settings.getEffectiveFocusMinutes(), this::finishFocus);
        breakTimer = new PomodoroTimer(currentBreakMinutes(), this::finishBreak);
        focusTimer.setTickListener(this::notifyUpdate);
        breakTimer.setTickListener(this::notifyUpdate);
    }

    public void setListeners(Runnable updateListener, Consumer<String> notificationListener) {
        this.updateListener = updateListener == null ? () -> { } : updateListener;
        this.notificationListener = notificationListener == null ? message -> { } : notificationListener;
        notifyUpdate();
    }

    public TimerSettings getSettings() {
        return settings;
    }

    public PomodoroTimer getFocusTimer() {
        return focusTimer;
    }

    public PomodoroTimer getBreakTimer() {
        return breakTimer;
    }

    public FocusSession getActiveSession() {
        return activeSession;
    }

    public Task getActiveTask() {
        return activeTask;
    }

    public List<FocusSession> getHistory() {
        return history.getSessions();
    }

    public int getCompletedInCycle() {
        return completedInCycle;
    }

    public boolean isLongBreakPending() {
        return longBreakPending;
    }

    public boolean hasActiveFocusSession() {
        return activeSession != null;
    }

    public void startFocus(Task task) {
        if (task == null) {
            throw new IllegalArgumentException("Select a task before starting a focus session.");
        }
        if (focusTimer.isRunning() || breakTimer.isRunning()) {
            throw new IllegalStateException("A Pomodoro timer is already running.");
        }
        if (activeSession != null) {
            resumeFocus();
            return;
        }
        if (task.isCompleted()) {
            throw new IllegalArgumentException("A completed task cannot be selected for focus.");
        }
        activeTask = task;
        activeSession = focusController.startSession(task.getId(), settings.getEffectiveFocusMinutes());
        activeSession.setTaskTitle(task.getTitle());
        focusTimer.reset(settings.getEffectiveFocusMinutes());
        focusTimer.start();
    }

    public void resumeFocus() {
        if (activeSession == null) {
            throw new IllegalStateException("There is no paused focus session to resume.");
        }
        if (breakTimer.isRunning()) {
            throw new IllegalStateException("Finish or reset the break before resuming focus.");
        }
        focusTimer.start();
    }

    public void pauseFocus() {
        focusTimer.pause();
    }

    public void resetFocus() {
        focusTimer.reset(settings.getEffectiveFocusMinutes());
        if (activeSession != null) {
            focusController.cancelSession();
            activeSession = null;
            activeTask = null;
        }
        notifyUpdate();
    }

    public void startBreak() {
        if (focusTimer.isRunning() || activeSession != null) {
            throw new IllegalStateException("Finish or reset the focus session before taking a break.");
        }
        if (breakTimer.isRunning()) {
            throw new IllegalStateException("The break timer is already running.");
        }
        if (breakTimer.isPaused()) {
            breakTimer.start();
        } else {
            breakTimer.reset(currentBreakMinutes());
            breakTimer.start();
        }
        int duration = currentBreakMinutes();
        notificationListener.accept(longBreakPending
                ? "Long break started. Take " + duration + " minutes to recharge."
                : "Break started. Take " + duration + " minutes to recharge.");
    }

    public void pauseBreak() {
        breakTimer.pause();
    }

    public void resetBreak() {
        breakTimer.reset(currentBreakMinutes());
    }

    public void updateSettings(TimerSettings updated) throws IOException {
        if (updated == null) {
            throw new IllegalArgumentException("Timer settings cannot be null.");
        }
        if (activeSession != null || focusTimer.isRunning() || breakTimer.isRunning() || breakTimer.isPaused()) {
            throw new IllegalStateException("Reset active timers before changing timer settings.");
        }
        saveSettings(updated);
        settings = updated;
        if (completedInCycle >= settings.getEffectiveSessionsBeforeLongBreak()) {
            completedInCycle = settings.getEffectiveSessionsBeforeLongBreak();
            longBreakPending = true;
            saveCycleState();
        }
        focusTimer.reset(settings.getEffectiveFocusMinutes());
        breakTimer.reset(currentBreakMinutes());
        notifyUpdate();
    }

    private void finishFocus() {
        FocusSession completed = focusController.finishSession();
        completed.setStatus(FocusSession.Status.COMPLETED);
        if (activeTask != null) {
            activeTask.addTrackedSeconds(completed.getDurationMinutes() * 60L);
            if (!activeTask.isCompleted()) {
                activeTask.setStatus(Task.Status.IN_PROGRESS);
            }
            taskController.updateTask(activeTask);
        }
        try {
            history.add(completed);
        } catch (IOException exception) {
            notificationListener.accept("Focus session completed, but history could not be saved: "
                    + exception.getMessage());
        }
        activeSession = null;
        activeTask = null;
        completedInCycle++;
        if (completedInCycle >= settings.getEffectiveSessionsBeforeLongBreak()) {
            completedInCycle = settings.getEffectiveSessionsBeforeLongBreak();
            longBreakPending = true;
        }
        try {
            saveCycleState();
        } catch (IOException exception) {
            notificationListener.accept("Could not save Pomodoro cycle progress: " + exception.getMessage());
        }
        focusTimer.reset(settings.getEffectiveFocusMinutes());
        notificationListener.accept(longBreakPending
                ? "Focus session complete. A long break is ready."
                : "Focus session complete. Great work!");
        notifyUpdate();
    }

    private void finishBreak() {
        if (longBreakPending) {
            completedInCycle = 0;
            longBreakPending = false;
            try {
                saveCycleState();
            } catch (IOException exception) {
                notificationListener.accept("Long break finished, but cycle progress could not be saved: "
                        + exception.getMessage());
            }
        }
        breakTimer.reset(currentBreakMinutes());
        notificationListener.accept("Break finished. Ready for the next focus session?");
        notifyUpdate();
    }

    private int currentBreakMinutes() {
        return longBreakPending
                ? settings.getEffectiveLongBreakMinutes() : settings.getEffectiveShortBreakMinutes();
    }

    private TimerSettings loadSettings() throws IOException {
        Properties properties = PomodoroStorage.load(settingsFile);
        if (properties.isEmpty()) {
            TimerSettings defaults = new TimerSettings();
            saveSettings(defaults);
            return defaults;
        }
        try {
            String savedMode = properties.getProperty("mode", "POMODORO");
            TimerSettings.Mode mode;
            int focusMinutes = Integer.parseInt(properties.getProperty("focusMinutes"));
            if ("COUNTDOWN".equals(savedMode)) {
                mode = TimerSettings.Mode.CUSTOM;
                focusMinutes = Integer.parseInt(
                        properties.getProperty("countdownMinutes", Integer.toString(focusMinutes)));
            } else {
                mode = TimerSettings.Mode.valueOf(savedMode);
            }
            TimerSettings loaded = new TimerSettings(
                    mode,
                    focusMinutes,
                    Integer.parseInt(properties.getProperty("shortBreakMinutes")),
                    Integer.parseInt(properties.getProperty("longBreakMinutes")),
                    Integer.parseInt(properties.getProperty("sessionsBeforeLongBreak")));
            if ("COUNTDOWN".equals(savedMode)) {
                saveSettings(loaded);
            }
            return loaded;
        } catch (IllegalArgumentException exception) {
            throw new IOException("Pomodoro settings file is invalid: " + settingsFile, exception);
        }
    }

    private void saveSettings(TimerSettings values) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("mode", values.getMode().name());
        properties.setProperty("focusMinutes", Integer.toString(values.getFocusMinutes()));
        properties.setProperty("shortBreakMinutes", Integer.toString(values.getShortBreakMinutes()));
        properties.setProperty("longBreakMinutes", Integer.toString(values.getLongBreakMinutes()));
        properties.setProperty("sessionsBeforeLongBreak",
                Integer.toString(values.getSessionsBeforeLongBreak()));
        PomodoroStorage.save(settingsFile, properties);
    }

    private void loadCycleState() throws IOException {
        Properties properties = PomodoroStorage.load(cycleFile);
        try {
            completedInCycle = Integer.parseInt(properties.getProperty("completedInCycle", "0"));
            String pending = properties.getProperty("longBreakPending", "false");
            if (!"true".equalsIgnoreCase(pending) && !"false".equalsIgnoreCase(pending)) {
                throw new NumberFormatException("invalid long break flag");
            }
            longBreakPending = Boolean.parseBoolean(pending);
            if (completedInCycle < 0 || completedInCycle > 12) {
                throw new NumberFormatException("cycle count out of range");
            }
        } catch (IllegalArgumentException exception) {
            throw new IOException("Pomodoro cycle file is invalid: " + cycleFile, exception);
        }
        if (completedInCycle >= settings.getEffectiveSessionsBeforeLongBreak()) {
            completedInCycle = settings.getEffectiveSessionsBeforeLongBreak();
            longBreakPending = true;
            saveCycleState();
        }
    }

    private void saveCycleState() throws IOException {
        Properties properties = new Properties();
        properties.setProperty("completedInCycle", Integer.toString(completedInCycle));
        properties.setProperty("longBreakPending", Boolean.toString(longBreakPending));
        PomodoroStorage.save(cycleFile, properties);
    }

    private void notifyUpdate() {
        updateListener.run();
    }
}
