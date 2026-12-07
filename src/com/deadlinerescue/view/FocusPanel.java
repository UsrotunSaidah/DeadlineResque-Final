package com.deadlinerescue.view;

import com.deadlinerescue.controller.AppController;
import com.deadlinerescue.controller.FocusManager;
import com.deadlinerescue.model.FocusSession;
import com.deadlinerescue.model.Task;
import com.deadlinerescue.model.TimerSettings;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Arc2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.ListCellRenderer;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;

/** Pomodoro focus page with task selection and working focus/break timers. */
public class FocusPanel extends JPanel {
    private static final String[] FOCUS_TIPS = {
        "Jauhkan distraksi, fokus satu tugas.",
        "Pecah pekerjaan besar menjadi langkah kecil yang jelas.",
        "Siapkan air minum sebelum memulai sesi fokus.",
        "Saat istirahat, berdiri dan regangkan badan sejenak."
    };

    private final AppController appController;
    private final FocusManager focusManager;
    private final JComboBox<Task> taskPicker = new JComboBox<>();
    private final DeadlinePill taskDeadlinePill = new DeadlinePill();
    private final JLabel sessionNumberLabel = new JLabel();
    private final JPanel sessionProgress = new JPanel(new GridLayout(1, 0, 6, 0));
    private final CircularProgress focusProgress = new CircularProgress(220, 12);
    private final CircularProgress breakProgress = new CircularProgress(130, 8);
    private final JButton startButton = new RoundedButton("START", Theme.SAGE, Theme.WHITE, false);
    private final JButton pauseButton = new RoundedButton("PAUSE", Theme.TAN, Theme.TEXT, false);
    private final JButton resetButton = new RoundedButton("RESET", Theme.CARD, Theme.RED, true);
    private final JButton breakButton = new RoundedButton("MULAI ISTIRAHAT", Theme.SAGE, Theme.WHITE, false);
    private final JButton pauseBreakButton = new RoundedButton("PAUSE", Theme.TAN, Theme.TEXT, false);
    private final JButton resetBreakButton = new RoundedButton("RESET", Theme.CARD, Theme.RED, true);
    private final JPanel historyRows = new JPanel();
    private final JLabel tipText = new JLabel();
    private final Timer tipsTimer = new Timer(20_000, event -> rotateTip());
    private int currentTip;
    private int displayedSessionCount;
    private int displayedSessionPosition = -1;

    public FocusPanel(AppController appController) {
        this.appController = appController;
        focusManager = appController.getFocusManager();
        setLayout(new BorderLayout());
        setBackground(Theme.BG_APP);

        add(createContent(), BorderLayout.CENTER);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                updateResponsiveLayout();
            }
        });

        loadTasks();
        focusManager.setListeners(this::refreshView, this::showNotification);
        tipsTimer.start();
        refreshView();
    }

    private void updateResponsiveLayout() {
        breakProgress.setDiameter(getHeight() < 680 ? 130 : 150);
    }

    private JButton createTimerSettingsButton() {
        JButton timerSettingsButton = new RoundedButton("Timer Settings", Theme.CARD, Theme.TEXT, false, true);
        timerSettingsButton.setIcon(IconFactory.icon(IconFactory.Type.SETTINGS, Theme.TEXT));
        timerSettingsButton.setIconTextGap(8);
        timerSettingsButton.setPreferredSize(new Dimension(192, 48));
        timerSettingsButton.setFont(Theme.font(12, Font.BOLD));
        timerSettingsButton.addActionListener(event -> showTimerSettings());
        return timerSettingsButton;
    }

    private JPanel createContent() {
        JPanel content = new JPanel(new GridBagLayout());
        content.setBackground(Theme.BG_APP);
        content.setBorder(new EmptyBorder(16, 24, 16, 24));

        JPanel leftColumn = new JPanel(new GridBagLayout());
        leftColumn.setOpaque(false);
        GridBagConstraints left = new GridBagConstraints();
        left.gridx = 0;
        left.weightx = 1.0;
        left.fill = GridBagConstraints.BOTH;
        left.insets = new Insets(0, 0, 10, 0);
        left.gridy = 0;
        left.weighty = 0;
        leftColumn.add(createTaskSelector(), left);
        left.gridy = 1;
        left.weighty = 0.70;
        left.insets = new Insets(0, 0, 12, 0);
        leftColumn.add(createFocusCard(), left);
        left.gridy = 2;
        left.weighty = 0.30;
        left.insets = new Insets(0, 0, 0, 0);
        leftColumn.add(createHistoryCard(), left);

        JPanel rightColumn = new JPanel(new GridBagLayout());
        rightColumn.setOpaque(false);
        GridBagConstraints right = new GridBagConstraints();
        right.gridx = 0;
        right.weightx = 1.0;
        right.fill = GridBagConstraints.BOTH;
        right.gridy = 0;
        right.weighty = 0.15;
        right.insets = new Insets(0, 0, 12, 0);
        rightColumn.add(createSessionCard(), right);
        right.gridy = 1;
        right.weighty = 0.50;
        right.insets = new Insets(0, 0, 12, 0);
        rightColumn.add(createBreakCard(), right);
        right.gridy = 2;
        right.weighty = 0.35;
        right.insets = new Insets(0, 0, 0, 0);
        rightColumn.add(createTipCard(), right);

        GridBagConstraints topActions = new GridBagConstraints();
        topActions.gridx = 0;
        topActions.gridy = 0;
        topActions.gridwidth = 2;
        topActions.weightx = 1.0;
        topActions.weighty = 0;
        topActions.anchor = GridBagConstraints.EAST;
        topActions.fill = GridBagConstraints.NONE;
        topActions.insets = new Insets(0, 0, 4, 0);
        content.add(createTimerSettingsButton(), topActions);

        GridBagConstraints column = new GridBagConstraints();
        column.gridy = 1;
        column.weighty = 1.0;
        column.fill = GridBagConstraints.BOTH;
        column.gridx = 0;
        column.weightx = 0.62;
        column.insets = new Insets(0, 0, 0, 16);
        content.add(leftColumn, column);
        column.gridx = 1;
        column.weightx = 0.38;
        column.insets = new Insets(0, 0, 0, 0);
        content.add(rightColumn, column);
        return content;
    }

    private JPanel createTaskSelector() {
        RoundedPanel selector = new RoundedPanel(Theme.CARD, 18);
        selector.setLayout(new BorderLayout(12, 0));
        selector.setBorder(new EmptyBorder(10, 14, 10, 14));

        JLabel label = new JLabel("Tugas terpilih");
        label.setFont(Theme.font(11, Font.BOLD));
        label.setForeground(Theme.TEXT);
        selector.add(label, BorderLayout.WEST);

        taskPicker.setFont(Theme.font(13, Font.PLAIN));
        taskPicker.setForeground(Theme.TEXT);
        taskPicker.setBackground(Theme.CARD);
        taskPicker.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton();
                arrow.setIcon(new DropdownArrowIcon());
                arrow.setBackground(Theme.CARD);
                arrow.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                arrow.setFocusPainted(false);
                arrow.setContentAreaFilled(false);
                arrow.setOpaque(false);
                arrow.setPreferredSize(new Dimension(34, 32));
                return arrow;
            }
        });
        taskPicker.setBorder(new LineBorder(Theme.SAGE_LIGHT, 1, true));
        taskPicker.setPreferredSize(new Dimension(180, 34));
        taskPicker.setRenderer(taskRenderer());
        taskPicker.addActionListener(event -> updateTaskDeadline());
        selector.add(taskPicker, BorderLayout.CENTER);
        selector.add(taskDeadlinePill, BorderLayout.EAST);
        updateTaskDeadline();
        return selector;
    }

    private void updateTaskDeadline() {
        Task selected = (Task) taskPicker.getSelectedItem();
        if (selected == null || selected.getDueDate() == null) {
            taskDeadlinePill.setStatus("Tanpa tenggat", Theme.TEXT_MUTED, Theme.TAN);
            return;
        }
        long daysUntilDue = ChronoUnit.DAYS.between(LocalDate.now(), selected.getDueDate().toLocalDate());
        if (daysUntilDue < 0) {
            taskDeadlinePill.setStatus("Tenggat lewat", Theme.RED, new Color(0xF9E2DD));
        } else if (daysUntilDue == 0) {
            taskDeadlinePill.setStatus("Tenggat hari ini", Theme.RED, new Color(0xF9E2DD));
        } else if (daysUntilDue == 1) {
            taskDeadlinePill.setStatus("Tenggat besok", Theme.NOTIF_UPCOMING_LABEL, Theme.NOTIF_UPCOMING_BG);
        } else {
            taskDeadlinePill.setStatus("Tenggat " + daysUntilDue + " hari lagi",
                    Theme.NOTIF_UPCOMING_LABEL, Theme.NOTIF_UPCOMING_BG);
        }
    }

    private ListCellRenderer<Task> taskRenderer() {
        return (list, task, index, selected, focused) -> {
            JLabel item = new JLabel(task == null ? "" : task.getTitle());
            item.setOpaque(true);
            item.setBorder(new EmptyBorder(5, 10, 5, 10));
            item.setBackground(selected ? Theme.SAGE_LIGHT : Theme.CARD);
            item.setForeground(selected ? Theme.WHITE : Theme.TEXT);
            item.setFont(Theme.font(13, Font.PLAIN));
            return item;
        };
    }

    private JPanel createFocusCard() {
        RoundedPanel card = createCard(8, 16, 8, 16);
        card.setLayout(new BorderLayout(0, 8));
        JPanel timerHolder = new JPanel(new GridBagLayout());
        timerHolder.setOpaque(false);
        timerHolder.add(focusProgress);
        card.add(timerHolder, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new GridBagLayout());
        buttons.setOpaque(false);
        GridBagConstraints button = new GridBagConstraints();
        button.gridy = 0;
        button.weightx = 1.0;
        button.fill = GridBagConstraints.HORIZONTAL;
        button.insets = new Insets(0, 0, 0, 12);
        buttons.add(startButton, button);
        button.gridx = 1;
        buttons.add(pauseButton, button);
        button.gridx = 2;
        button.insets = new Insets(0, 0, 0, 0);
        buttons.add(resetButton, button);
        startButton.addActionListener(this::startFocus);
        pauseButton.addActionListener(event -> pauseFocus());
        resetButton.addActionListener(event -> resetFocus());
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createSessionCard() {
        RoundedPanel card = createCard(14, 16, 14, 16);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Session Counter");
        title.setFont(Theme.font(13, Font.BOLD));
        title.setForeground(Theme.TEXT);
        sessionNumberLabel.setFont(Theme.font(18, Font.BOLD));
        sessionNumberLabel.setForeground(Theme.SAGE);
        sessionProgress.setOpaque(false);
        sessionProgress.setPreferredSize(new Dimension(200, 8));
        sessionProgress.setMinimumSize(new Dimension(80, 8));
        sessionProgress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        sessionNumberLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        sessionProgress.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(6));
        card.add(sessionNumberLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(sessionProgress);
        return card;
    }

    private void updateSessionProgress(int sessionCount, int currentSession) {
        if (displayedSessionCount == sessionCount && displayedSessionPosition == currentSession) {
            return;
        }
        displayedSessionCount = sessionCount;
        displayedSessionPosition = currentSession;
        sessionProgress.removeAll();
        for (int index = 0; index < sessionCount; index++) {
            sessionProgress.add(new SessionSegment(
                    index < currentSession ? Theme.SAGE : Theme.TAN));
        }
        sessionProgress.revalidate();
        sessionProgress.repaint();
    }

    private JPanel createBreakCard() {
        RoundedPanel card = createCard(12, 16, 12, 16);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Break Timer");
        title.setFont(Theme.font(15, Font.BOLD));
        title.setForeground(Theme.TEXT);
        JLabel description = new JLabel("Waktunya rehat sejenak");
        description.setFont(Theme.font(12, Font.PLAIN));
        description.setForeground(Theme.TEXT_MUTED);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        breakProgress.setAlignmentX(Component.CENTER_ALIGNMENT);
        description.setAlignmentX(Component.CENTER_ALIGNMENT);
        breakButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        breakButton.setFont(Theme.font(10, Font.BOLD));
        breakButton.setPreferredSize(new Dimension(148, 32));
        breakButton.setMaximumSize(new Dimension(148, 32));
        breakButton.addActionListener(event -> startBreak());
        pauseBreakButton.setPreferredSize(new Dimension(80, 30));
        pauseBreakButton.setMaximumSize(new Dimension(80, 30));
        resetBreakButton.setPreferredSize(new Dimension(80, 30));
        resetBreakButton.setMaximumSize(new Dimension(80, 30));
        pauseBreakButton.addActionListener(event -> pauseBreak());
        resetBreakButton.addActionListener(event -> resetBreak());

        JPanel breakActions = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 6, 0));
        breakActions.setOpaque(false);
        breakActions.add(pauseBreakButton);
        breakActions.add(resetBreakButton);
        card.add(title);
        card.add(Box.createVerticalStrut(8));
        card.add(breakProgress);
        card.add(Box.createVerticalStrut(8));
        card.add(description);
        card.add(Box.createVerticalStrut(6));
        card.add(breakButton);
        card.add(Box.createVerticalStrut(4));
        card.add(breakActions);
        return card;
    }

    private JPanel createTipCard() {
        RoundedPanel card = createCard(14, 16, 14, 16);
        card.setLayout(new BorderLayout(12, 0));
        JLabel icon = new JLabel(IconFactory.icon(IconFactory.Type.LIGHTBULB, Theme.SAGE));
        icon.setPreferredSize(new Dimension(24, 24));
        card.add(icon, BorderLayout.WEST);

        JPanel copy = new JPanel(new GridBagLayout());
        copy.setOpaque(false);
        JPanel copyContent = new JPanel();
        copyContent.setOpaque(false);
        copyContent.setLayout(new BoxLayout(copyContent, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Focus tip");
        title.setFont(Theme.font(13, Font.BOLD));
        title.setForeground(Theme.TEXT);
        tipText.setText("<html><body style='width:180px'>" + FOCUS_TIPS[0] + "</body></html>");
        tipText.setFont(Theme.font(12, Font.PLAIN));
        tipText.setForeground(Theme.TEXT_MUTED);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        tipText.setAlignmentX(Component.LEFT_ALIGNMENT);
        copyContent.add(title);
        copyContent.add(Box.createVerticalStrut(4));
        copyContent.add(tipText);
        GridBagConstraints copyConstraints = new GridBagConstraints();
        copyConstraints.gridx = 0;
        copyConstraints.gridy = 0;
        copyConstraints.weightx = 1.0;
        copyConstraints.anchor = GridBagConstraints.WEST;
        copy.add(copyContent, copyConstraints);
        card.add(copy, BorderLayout.CENTER);
        return card;
    }

    private JPanel createHistoryCard() {
        RoundedPanel card = createCard(10, 16, 10, 16);
        card.setLayout(new BorderLayout(0, 4));
        JLabel title = new JLabel("Focus History");
        title.setFont(Theme.font(14, Font.BOLD));
        title.setForeground(Theme.TEXT);
        card.add(title, BorderLayout.NORTH);
        historyRows.setOpaque(false);
        historyRows.setLayout(new BoxLayout(historyRows, BoxLayout.Y_AXIS));
        card.add(historyRows, BorderLayout.CENTER);
        refreshHistory();
        return card;
    }

    private RoundedPanel createCard(int top, int left, int bottom, int right) {
        RoundedPanel card = new RoundedPanel();
        card.setBorder(BorderFactory.createCompoundBorder(
                new EmptyBorder(6, 6, 6, 6), new EmptyBorder(top, left, bottom, right)));
        return card;
    }

    private void refreshHistory() {
        historyRows.removeAll();
        List<FocusSession> completed = new ArrayList<>(focusManager.getHistory());
        completed.removeIf(session -> session.getEndTime() == null);
        completed.sort(Comparator.comparing(FocusSession::getEndTime).reversed());
        for (int index = 0; index < 3; index++) {
            if (index > 0) {
                JPanel separator = new JPanel();
                separator.setOpaque(true);
                separator.setBackground(Theme.TAN);
                separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
                historyRows.add(separator);
            }
            if (index < completed.size()) {
                historyRows.add(createHistoryRow(completed.get(index)));
            } else {
                historyRows.add(createEmptyHistoryRow());
            }
        }
        historyRows.revalidate();
        historyRows.repaint();
    }

    private JPanel createHistoryRow(FocusSession session) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(5, 0, 5, 0));
        Task task = appController.getTaskController().findTaskById(session.getTaskId()).orElse(null);
        String title = !session.getTaskTitle().isBlank() ? session.getTaskTitle()
                : task == null ? "Task " + session.getTaskId() : task.getTitle();
        JLabel taskName = new JLabel(title);
        taskName.setFont(Theme.font(12, Font.BOLD));
        taskName.setForeground(Theme.TEXT);
        String started = session.getStartTime().format(DateTimeFormatter.ofPattern("MMM d, HH:mm"));
        JLabel duration = new JLabel(started + " · " + session.getDurationMinutes() + "m");
        duration.setFont(Theme.font(11, Font.PLAIN));
        duration.setForeground(Theme.TEXT_MUTED);
        JLabel ago = new JLabel("Completed", JLabel.RIGHT);
        ago.setFont(Theme.font(11, Font.PLAIN));
        ago.setForeground(Theme.TEXT_MUTED);
        JPanel taskDetails = new JPanel(new BorderLayout(8, 0));
        taskDetails.setOpaque(false);
        taskDetails.add(taskName, BorderLayout.CENTER);
        taskDetails.add(duration, BorderLayout.EAST);
        row.add(taskDetails, BorderLayout.CENTER);
        row.add(ago, BorderLayout.EAST);
        return row;
    }

    private JPanel createEmptyHistoryRow() {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(5, 0, 5, 0));
        JLabel empty = new JLabel("Belum ada sesi fokus selesai");
        empty.setFont(Theme.font(11, Font.PLAIN));
        empty.setForeground(Theme.TEXT_MUTED);
        row.add(empty, BorderLayout.CENTER);
        return row;
    }

    private void loadTasks() {
        Task selected = focusManager.getActiveTask();
        if (selected == null) {
            selected = (Task) taskPicker.getSelectedItem();
        }
        taskPicker.removeAllItems();
        boolean selectedAvailable = false;
        for (Task task : appController.getTaskController().getPendingTasks()) {
            taskPicker.addItem(task);
            if (selected != null && selected.getId() == task.getId()) {
                taskPicker.setSelectedItem(task);
                selectedAvailable = true;
            }
        }
        if (selected != null && !selectedAvailable) {
            taskPicker.addItem(selected);
            taskPicker.setSelectedItem(selected);
        }
        taskPicker.setRenderer(taskRenderer());
    }

    public void refreshTasks() {
        loadTasks();
        refreshView();
    }

    public void startFocusForTask(Task task) {
        if (task == null) {
            throw new IllegalArgumentException("Select a task before starting a focus session.");
        }
        Task activeTask = focusManager.getActiveTask();
        if (focusManager.hasActiveFocusSession()
                && (activeTask == null || activeTask.getId() != task.getId())) {
            JOptionPane.showMessageDialog(this,
                    "Selesaikan atau reset sesi fokus yang aktif sebelum memilih tugas lain.",
                    "Focus Mode", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        loadTasks();
        taskPicker.setSelectedItem(task);
        if (!focusManager.getFocusTimer().isRunning()) {
            startFocus(null);
        }
    }

    private void startFocus(ActionEvent event) {
        try {
            if (focusManager.hasActiveFocusSession()) {
                focusManager.resumeFocus();
            } else {
                focusManager.startFocus((Task) taskPicker.getSelectedItem());
            }
        } catch (IllegalArgumentException | IllegalStateException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Focus Mode", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void pauseFocus() {
        focusManager.pauseFocus();
    }

    private void resetFocus() {
        focusManager.resetFocus();
    }

    private void startBreak() {
        try {
            focusManager.startBreak();
        } catch (IllegalStateException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Break Timer", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void pauseBreak() {
        focusManager.pauseBreak();
    }

    private void resetBreak() {
        focusManager.resetBreak();
    }

    private void refreshView() {
        TimerSettings settings = focusManager.getSettings();
        int focusSeconds = focusManager.getFocusTimer().getRemainingSeconds();
        int breakSeconds = focusManager.getBreakTimer().getRemainingSeconds();
        int cycle = focusManager.getCompletedInCycle();
        boolean focusRunning = focusManager.getFocusTimer().isRunning();
        boolean breakRunning = focusManager.getBreakTimer().isRunning();
        boolean focusPaused = focusManager.hasActiveFocusSession() && !focusRunning;
        Task activeTask = focusManager.getActiveTask();

        focusProgress.setTimerText(formatTime(focusSeconds),
                "/ " + formatTime(settings.getEffectiveFocusMinutes() * 60),
                activeTask == null ? "Sesi Fokus Siap" : activeTask.getTitle());
        int sessionsPerCycle = settings.getEffectiveSessionsBeforeLongBreak();
        int currentSession = Math.min(cycle + 1, sessionsPerCycle);
        sessionNumberLabel.setText("Sesi Ke-" + currentSession
                + " / " + sessionsPerCycle);
        updateSessionProgress(sessionsPerCycle, currentSession);
        breakProgress.setTimerText(formatTime(breakSeconds), "",
                focusManager.isLongBreakPending() ? "Istirahat panjang" : "Istirahat pendek");
        focusProgress.setProgress(focusManager.getFocusTimer().getRemainingFraction());
        breakProgress.setProgress(focusManager.getBreakTimer().getRemainingFraction());
        startButton.setText(focusPaused ? "LANJUTKAN" : "START");
        startButton.setEnabled(!focusRunning && !breakRunning);
        pauseButton.setEnabled(focusRunning);
        taskPicker.setEnabled(!focusManager.hasActiveFocusSession() && !breakRunning);
        breakButton.setText(breakRunning ? "ISTIRAHAT BERJALAN" : "MULAI ISTIRAHAT");
        breakButton.setEnabled(!focusRunning && !focusManager.hasActiveFocusSession() && !breakRunning);
        pauseBreakButton.setEnabled(breakRunning);
        resetBreakButton.setEnabled(true);
        refreshHistory();
        revalidate();
        repaint();
    }

    private void showTimerSettings() {
        TimerSettings current = focusManager.getSettings();
        JComboBox<TimerSettings.Mode> mode = new JComboBox<>(TimerSettings.Mode.values());
        mode.setSelectedItem(current.getMode());
        int initialFocusMinutes = current.getEffectiveFocusMinutes();
        int initialLongBreakMinutes = current.getEffectiveLongBreakMinutes();
        JSpinner focusHours = new JSpinner(new SpinnerNumberModel(
                initialFocusMinutes / 60, 0, 24, 1));
        JSpinner focusMinutes = new JSpinner(new SpinnerNumberModel(
                initialFocusMinutes % 60, 0, 59, 1));
        JSpinner longBreakHours = new JSpinner(new SpinnerNumberModel(
                initialLongBreakMinutes / 60.0, 1.0 / 60, 24.0, 0.25));
        JSpinner shortBreakMinutes = new JSpinner(new SpinnerNumberModel(
                current.getEffectiveShortBreakMinutes(), 1, 60, 1));
        JSpinner sessions = new JSpinner(new SpinnerNumberModel(
                current.getEffectiveSessionsBeforeLongBreak(), 1, 12, 1));
        JPanel inputs = new JPanel(new GridLayout(6, 2, 10, 8));
        inputs.add(new JLabel("Timer mode"));
        inputs.add(mode);
        inputs.add(new JLabel("Focus duration (hours)"));
        inputs.add(focusHours);
        inputs.add(new JLabel("Focus duration (minutes)"));
        inputs.add(focusMinutes);
        inputs.add(new JLabel("Long break (hours)"));
        inputs.add(longBreakHours);
        inputs.add(new JLabel("Short break (minutes)"));
        inputs.add(shortBreakMinutes);
        inputs.add(new JLabel("Focus sessions before long break"));
        inputs.add(sessions);
        JPanel fields = new JPanel(new BorderLayout(0, 8));
        fields.add(inputs, BorderLayout.CENTER);
        JLabel hint = new JLabel("Pomodoro starts at 25/5; changing its durations switches to Custom Timer.");
        hint.setFont(Theme.font(11, Font.PLAIN));
        hint.setForeground(Theme.TEXT_MUTED);
        fields.add(hint, BorderLayout.SOUTH);
        boolean[] syncingMode = {false};
        Runnable updateModeFields = () -> {
            TimerSettings.Mode selectedMode = (TimerSettings.Mode) mode.getSelectedItem();
            if (selectedMode == TimerSettings.Mode.POMODORO) {
                syncingMode[0] = true;
                focusHours.setValue(0);
                focusMinutes.setValue(25);
                longBreakHours.setValue(0.25);
                shortBreakMinutes.setValue(5);
                sessions.setValue(4);
                syncingMode[0] = false;
            }
            focusHours.setEnabled(true);
            focusMinutes.setEnabled(true);
            shortBreakMinutes.setEnabled(true);
            longBreakHours.setEnabled(true);
            sessions.setEnabled(true);
        };
        mode.addActionListener(event -> updateModeFields.run());
        focusHours.addChangeListener(event -> switchToCustomTimer(mode, syncingMode[0]));
        focusMinutes.addChangeListener(event -> switchToCustomTimer(mode, syncingMode[0]));
        longBreakHours.addChangeListener(event -> switchToCustomTimer(mode, syncingMode[0]));
        shortBreakMinutes.addChangeListener(event -> switchToCustomTimer(mode, syncingMode[0]));
        sessions.addChangeListener(event -> switchToCustomTimer(mode, syncingMode[0]));
        updateModeFields.run();
        if (JOptionPane.showConfirmDialog(this, fields, "Timer Settings",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            focusHours.commitEdit();
            focusMinutes.commitEdit();
            shortBreakMinutes.commitEdit();
            longBreakHours.commitEdit();
            sessions.commitEdit();
            int focusDuration = (Integer) focusHours.getValue() * 60
                    + (Integer) focusMinutes.getValue();
            int longBreakDuration = (int) Math.round(
                    ((Number) longBreakHours.getValue()).doubleValue() * 60);
            focusManager.updateSettings(new TimerSettings(
                    (TimerSettings.Mode) mode.getSelectedItem(),
                    focusDuration,
                    (Integer) shortBreakMinutes.getValue(),
                    longBreakDuration,
                    (Integer) sessions.getValue()));
        } catch (IllegalArgumentException | IllegalStateException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Invalid Timer Settings", JOptionPane.WARNING_MESSAGE);
        } catch (java.text.ParseException exception) {
            JOptionPane.showMessageDialog(this, "Enter valid whole-number timer durations.",
                    "Invalid Timer Settings", JOptionPane.WARNING_MESSAGE);
        } catch (java.io.IOException exception) {
            JOptionPane.showMessageDialog(this, "Timer settings could not be saved: "
                    + exception.getMessage(), "Timer Settings", JOptionPane.ERROR_MESSAGE);
        }

    }

    private void switchToCustomTimer(JComboBox<TimerSettings.Mode> mode, boolean syncing) {
        if (!syncing && mode.getSelectedItem() == TimerSettings.Mode.POMODORO) {
            mode.setSelectedItem(TimerSettings.Mode.CUSTOM);
        }
    }

    private void showNotification(String message) {
        java.awt.Toolkit.getDefaultToolkit().beep();
        JOptionPane.showMessageDialog(this, message, "Pomodoro", JOptionPane.INFORMATION_MESSAGE);
    }

    private void rotateTip() {
        currentTip = (currentTip + 1) % FOCUS_TIPS.length;
        tipText.setText("<html><body style='width:180px'>" + FOCUS_TIPS[currentTip] + "</body></html>");
    }

    private static String formatTime(int seconds) {
        int safeSeconds = Math.max(0, seconds);
        if (safeSeconds >= 3600) {
            return String.format("%02d:%02d:%02d", safeSeconds / 3600,
                    (safeSeconds % 3600) / 60, safeSeconds % 60);
        }
        return String.format("%02d:%02d", safeSeconds / 60, safeSeconds % 60);
    }

    private static class DeadlinePill extends JLabel {
        private Color fillColor = Theme.TAN;

        DeadlinePill() {
            setFont(Theme.font(10, Font.BOLD));
            setHorizontalAlignment(JLabel.CENTER);
            setBorder(new EmptyBorder(5, 9, 5, 9));
            setOpaque(false);
        }

        void setStatus(String text, Color foreground, Color background) {
            setText(text);
            setForeground(foreground);
            fillColor = background;
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            applyRenderingHints(g);
            g.setColor(fillColor);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static class SessionSegment extends JPanel {
        private final Color fillColor;

        SessionSegment(Color fillColor) {
            this.fillColor = fillColor;
            setOpaque(false);
            setPreferredSize(new Dimension(1, 8));
            setMinimumSize(new Dimension(1, 8));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            applyRenderingHints(g);
            g.setColor(fillColor);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g.dispose();
        }
    }

    /** Timer ring with centered text, round-cap progress, and a visible track. */
    private static class CircularProgress extends JPanel {
        private int diameter;
        private final int strokeWidth;
        private double progress = 1.0;
        private String mainText = "";
        private String secondaryText = "";
        private String subtitle = "";

        CircularProgress(int diameter, int strokeWidth) {
            this.diameter = diameter;
            this.strokeWidth = strokeWidth;
            setOpaque(false);
            setPreferredSize(new Dimension(diameter, diameter));
            setMinimumSize(new Dimension(diameter, diameter));
            setMaximumSize(new Dimension(diameter, diameter));
        }

        void setDiameter(int diameter) {
            if (this.diameter == diameter) {
                return;
            }
            this.diameter = diameter;
            Dimension size = new Dimension(diameter, diameter);
            setPreferredSize(size);
            setMinimumSize(size);
            setMaximumSize(size);
            revalidate();
            repaint();
        }

        void setProgress(double progress) {
            this.progress = Math.max(0.0, Math.min(1.0, progress));
            repaint();
        }

        void setTimerText(String mainText, String secondaryText, String subtitle) {
            this.mainText = mainText;
            this.secondaryText = secondaryText;
            this.subtitle = subtitle;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            applyRenderingHints(g);
            int inset = strokeWidth / 2 + 2;
            int size = Math.max(1, Math.min(getWidth(), getHeight()) - 2 * inset);
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;
            g.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Theme.TAN);
            g.draw(new Arc2D.Double(x, y, size, size, 90, -360, Arc2D.OPEN));
            g.setColor(Theme.SAGE);
            g.draw(new Arc2D.Double(x, y, size, size, 90, -360 * progress, Arc2D.OPEN));
            drawCenteredTimerText(g);
            g.dispose();
        }

        private void drawCenteredTimerText(Graphics2D g) {
            Font mainFont = Theme.font(diameter >= 200 ? 40 : 22, Font.BOLD);
            Font secondaryFont = Theme.font(16, Font.PLAIN);
            Font subtitleFont = Theme.font(13, Font.PLAIN);
            g.setFont(mainFont);
            int mainWidth = g.getFontMetrics().stringWidth(mainText);
            int secondaryWidth = 0;
            if (!secondaryText.isEmpty()) {
                g.setFont(secondaryFont);
                secondaryWidth = g.getFontMetrics().stringWidth(secondaryText);
            }
            boolean inline = !secondaryText.isEmpty()
                    && mainWidth + secondaryWidth + 4 <= diameter * 0.70;
            int lineGap = 2;
            int subtitleGap = 8;
            int mainHeight = g.getFontMetrics(mainFont).getHeight();
            int secondaryHeight = inline || secondaryText.isEmpty()
                    ? 0 : g.getFontMetrics(secondaryFont).getHeight();
            int subtitleHeight = subtitle.isEmpty() ? 0 : g.getFontMetrics(subtitleFont).getHeight();
            int totalHeight = mainHeight + (inline ? 0 : secondaryHeight) + subtitleHeight
                    + (inline || secondaryText.isEmpty() ? 0 : lineGap)
                    + (subtitle.isEmpty() ? 0 : subtitleGap);
            int top = (getHeight() - totalHeight) / 2;
            int baseline = top + g.getFontMetrics(mainFont).getAscent();
            g.setColor(Theme.TEXT);
            g.setFont(mainFont);
            if (inline) {
                int combinedWidth = mainWidth + secondaryWidth + 4;
                int startX = (getWidth() - combinedWidth) / 2;
                g.drawString(mainText, startX, baseline);
                g.setFont(secondaryFont);
                int secondaryBaseline = baseline + g.getFontMetrics(mainFont).getAscent()
                        - g.getFontMetrics(secondaryFont).getAscent();
                g.drawString(secondaryText, startX + mainWidth + 4, secondaryBaseline);
            } else {
                g.drawString(mainText, (getWidth() - mainWidth) / 2, baseline);
                if (!secondaryText.isEmpty()) {
                    g.setFont(secondaryFont);
                    int secondaryBaseline = top + mainHeight + lineGap
                            + g.getFontMetrics(secondaryFont).getAscent();
                    g.drawString(secondaryText,
                            (getWidth() - g.getFontMetrics().stringWidth(secondaryText)) / 2,
                            secondaryBaseline);
                }
            }
            if (!subtitle.isEmpty()) {
                g.setFont(subtitleFont);
                g.setColor(Theme.TEXT_MUTED);
                int subtitleBaseline = top + mainHeight
                        + (inline || secondaryText.isEmpty() ? 0 : secondaryHeight + lineGap)
                        + subtitleGap + g.getFontMetrics().getAscent();
                g.drawString(subtitle, (getWidth() - g.getFontMetrics().stringWidth(subtitle)) / 2,
                        subtitleBaseline);
            }
        }
    }

    private static void applyRenderingHints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    private static class DropdownArrowIcon implements javax.swing.Icon {
        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            applyRenderingHints(g);
            g.setColor(Theme.SAGE);
            int centerX = x + getIconWidth() / 2;
            int centerY = y + getIconHeight() / 2;
            int[] xPoints = {centerX - 4, centerX + 4, centerX};
            int[] yPoints = {centerY - 2, centerY - 2, centerY + 3};
            g.fillPolygon(xPoints, yPoints, 3);
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return 12;
        }

        @Override
        public int getIconHeight() {
            return 12;
        }
    }

    /** Rounded, hand-painted control button with disabled, outline, and shadow states. */
    private static class RoundedButton extends JButton {
        private static final int SHADOW_INSET = 6;
        private static final int CARD_RADIUS = 14;
        private final Color baseColor;
        private final Color textColor;
        private final boolean outline;
        private final boolean shadow;

        RoundedButton(String text, Color background, Color foreground, boolean outline) {
            this(text, background, foreground, outline, false);
        }

        RoundedButton(String text, Color background, Color foreground, boolean outline, boolean shadow) {
            super(text);
            baseColor = background;
            textColor = foreground;
            this.outline = outline;
            this.shadow = shadow;
            setFont(Theme.font(12, Font.BOLD));
            setForeground(textColor);
            setBorder(shadow ? new EmptyBorder(14, 16, 14, 16) : new EmptyBorder(8, 10, 8, 10));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if (text.equals("START") || text.equals("PAUSE") || text.equals("RESET")) {
                setPreferredSize(new Dimension(100, 36));
                setMinimumSize(new Dimension(72, 36));
                setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            }
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            applyRenderingHints(g);
            boolean enabled = isEnabled();
            Color fill = baseColor;
            Color foreground = textColor;
            if (!enabled) {
                fill = new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), 95);
                foreground = new Color(Theme.TEXT_MUTED.getRed(), Theme.TEXT_MUTED.getGreen(),
                        Theme.TEXT_MUTED.getBlue(), 180);
            } else if (getModel().isRollover()) {
                fill = baseColor.darker();
            }
            int inset = shadow ? SHADOW_INSET : 0;
            int radius = shadow ? CARD_RADIUS : 10;
            int width = getWidth() - inset * 2;
            int height = getHeight() - inset * 2;
            if (shadow) {
                g.setColor(Theme.SHADOW_SOFT_1);
                g.fillRoundRect(inset - 4, inset - 4, width + 8, height + 8, radius + 8, radius + 8);
                g.setColor(Theme.SHADOW_SOFT_2);
                g.fillRoundRect(inset - 3, inset - 3, width + 6, height + 6, radius + 6, radius + 6);
                g.setColor(Theme.SHADOW_SOFT_3);
                g.fillRoundRect(inset - 2, inset - 2, width + 4, height + 4, radius + 4, radius + 4);
                g.setColor(Theme.SHADOW_SOFT_4);
                g.fillRoundRect(inset - 1, inset - 1, width + 2, height + 2, radius + 2, radius + 2);
            }
            if (outline) {
                g.setColor(enabled ? Theme.CARD : Theme.BG_APP);
                g.fillRoundRect(inset, inset, width - 1, height - 1, radius, radius);
                g.setColor(enabled ? Theme.RED : Theme.RED.brighter());
                g.setStroke(new BasicStroke(1.5f));
                g.drawRoundRect(inset + 1, inset + 1, width - 3, height - 3, radius, radius);
            } else {
                g.setColor(fill);
                g.fillRoundRect(inset, inset, shadow ? width : width - 1, shadow ? height : height - 1,
                        radius, radius);
            }
            String text = getText();
            Icon icon = getIcon();
            Font font = getFont();
            g.setFont(font);
            int textWidth = text == null ? 0 : g.getFontMetrics().stringWidth(text);
            int iconWidth = icon == null ? 0 : icon.getIconWidth();
            int gap = iconWidth > 0 && textWidth > 0 ? getIconTextGap() : 0;
            int totalWidth = iconWidth + gap + textWidth;
            int x = Math.max(8, (getWidth() - totalWidth) / 2);
            int centerY = getHeight() / 2;
            if (icon != null) {
                icon.paintIcon(this, g, x, centerY - icon.getIconHeight() / 2);
                x += iconWidth + gap;
            }
            if (textWidth > 0) {
                g.setColor(foreground);
                g.drawString(text, x, centerY + (g.getFontMetrics().getAscent()
                        - g.getFontMetrics().getDescent()) / 2);
            }
            g.dispose();
        }
    }
}
