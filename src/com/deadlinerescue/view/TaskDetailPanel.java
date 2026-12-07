package com.deadlinerescue.view;

import com.deadlinerescue.controller.AppController;
import com.deadlinerescue.controller.PriorityController;
import com.deadlinerescue.model.Subtask;
import com.deadlinerescue.model.Task;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListCellRenderer;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;

/**
 * Task Detail page: information, progress and subtasks, deadline countdown, priority score,
 * status management, time tracking and notes for one task.
 */
public class TaskDetailPanel extends JPanel {
    private static final DateTimeFormatter DUE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AppController appController;
    private final Runnable backListener;
    private final JLabel titleLabel = new JLabel("TASK DETAIL");
    private final ScrollContent content = new ScrollContent();
    private final JScrollPane scroll;
    private final Timer clock;

    private Task task;
    private Task trackingTask;
    private long trackingStartMillis;
    private boolean updating;

    private JLabel daysValue;
    private JLabel hoursValue;
    private JLabel minsValue;
    private JLabel countdownCaption;
    private JLabel trackedLabel;

    public TaskDetailPanel(AppController appController) {
        this(appController, () -> { });
    }

    public TaskDetailPanel(AppController appController, Consumer<String> pageListener) {
        this(appController, () -> pageListener.accept("tasks"));
    }

    /** {@code backListener} is invoked by the "Kembali" button to return to the previous page. */
    public TaskDetailPanel(AppController appController, Runnable backListener) {
        this.appController = appController;
        this.backListener = backListener;
        setLayout(new BorderLayout());
        setBackground(Theme.BG_APP);
        add(createHeader(), BorderLayout.NORTH);

        content.setLayout(new BorderLayout());
        content.setBackground(Theme.BG_APP);
        content.setBorder(new EmptyBorder(14, 24, 16, 24));
        scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.BG_APP);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        clock = new Timer(1000, event -> tickClock());
        clock.start();
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                ensureTask();
                rebuild();
            }
        });
        ensureTask();
        rebuild();
    }

    /** Shows the given task (called from Priority Center, the task list, etc.). */
    public void showTask(Task newTask) {
        if (trackingTask != null && trackingTask != newTask) {
            stopTracking();
        }
        this.task = newTask;
        scroll.getViewport().setViewPosition(new Point(0, 0));
        rebuild();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.HEADER_BAR);
        header.setBorder(new EmptyBorder(12, 24, 12, 24));
        titleLabel.setFont(Theme.font(20, Font.BOLD));
        titleLabel.setForeground(Theme.TEXT);

        ActionButton back = new ActionButton("Kembali", Theme.SAGE, Theme.WHITE, false);
        back.setIcon(new BackArrowIcon());
        back.setIconTextGap(6);
        back.setToolTipText("Kembali ke halaman sebelumnya");
        back.addActionListener(event -> backListener.run());
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);
        left.add(back);
        left.add(titleLabel);
        header.add(left, BorderLayout.CENTER);
        return header;
    }

    /** Falls back to the highest-priority task when nothing (valid) is selected. */
    private void ensureTask() {
        if (task != null && appController.getTaskController().findTaskById(task.getId()).isPresent()) {
            return;
        }
        var ranking = appController.getPriorityController().getRanking(LocalDateTime.now());
        if (!ranking.isEmpty()) {
            task = ranking.get(0).task();
        } else {
            task = appController.getTaskController().getTasks().stream().findFirst().orElse(null);
        }
    }

    // ---- building ------------------------------------------------------------------------

    private void rebuild() {
        Point position = scroll.getViewport().getViewPosition();
        content.removeAll();
        if (task == null) {
            titleLabel.setText("TASK DETAIL");
            JLabel empty = new JLabel("Belum ada tugas. Tambahkan tugas terlebih dahulu.", SwingConstants.CENTER);
            empty.setFont(Theme.font(14, Font.PLAIN));
            empty.setForeground(Theme.TEXT_MUTED);
            content.add(empty, BorderLayout.CENTER);
            content.revalidate();
            content.repaint();
            return;
        }
        titleLabel.setText("TASK DETAIL: " + task.getTitle().toUpperCase());

        JPanel body = new JPanel(new BorderLayout(12, 0));
        body.setOpaque(false);
        body.add(createLeftColumn(), BorderLayout.CENTER);
        body.add(LayoutUtil.fixedWidth(createRightColumn(), 320), BorderLayout.EAST);
        content.add(body, BorderLayout.CENTER);

        tickClock();
        content.revalidate();
        content.repaint();
        SwingUtilities.invokeLater(() -> scroll.getViewport().setViewPosition(position));
    }

    private JPanel createLeftColumn() {
        JPanel column = new JPanel(new StackLayout(10));
        column.setOpaque(false);
        column.add(createInfoCard());
        column.add(createProgressCard());
        column.add(createSubtasksCard(), StackLayout.FILL);
        return column;
    }

    private JPanel createRightColumn() {
        JPanel column = new JPanel(new StackLayout(10));
        column.setOpaque(false);
        column.add(createCountdownCard());
        column.add(createScoreStatusRow());
        column.add(createTimeTrackingCard());
        column.add(createNotesCard(), StackLayout.FILL);
        return column;
    }

    private GridBagConstraints columnConstraints() {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        return c;
    }

    private RoundedPanel card() {
        return card(18);
    }

    private RoundedPanel card(int sidePadding) {
        RoundedPanel card = new RoundedPanel(Theme.CARD, 14);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, sidePadding, 14, sidePadding));
        return card;
    }

    private JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(14, Font.BOLD));
        label.setForeground(Theme.TEXT);
        return label;
    }

    // ---- left column ---------------------------------------------------------------------

    private JPanel createInfoCard() {
        RoundedPanel card = card();
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(sectionTitle("Task Information"), BorderLayout.WEST);
        ActionButton edit = new ActionButton("Edit Tugas", Theme.SAGE, Theme.WHITE, false);
        edit.setPreferredSize(new Dimension(104, 30));
        edit.addActionListener(event -> editTask());
        top.add(edit, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        JPanel rows = new JPanel(new StackLayout(0));
        rows.setBackground(Theme.BG_APP);
        rows.setBorder(BorderFactory.createLineBorder(Theme.TAN));
        String due = task.getDueDate() == null ? "-" : task.getDueDate().format(DUE_FORMAT);
        String[][] info = {
            {"Title", task.getTitle()},
            {"Description", task.getDescription() == null ? "" : task.getDescription()},
            {"Project", task.getProject().isEmpty() ? "-" : task.getProject()},
            {"Deadline", due}
        };
        for (int i = 0; i < info.length; i++) {
            JLabel key = new JLabel(info[i][0] + ":");
            key.setFont(Theme.font(13, Font.BOLD));
            key.setForeground(Theme.TEXT);
            key.setVerticalAlignment(SwingConstants.TOP);
            JPanel row = new JPanel(new BorderLayout(8, 0));
            row.setOpaque(false);
            row.setBorder(BorderFactory.createCompoundBorder(
                    new MatteBorder(0, 0, i < info.length - 1 ? 1 : 0, 0, Theme.TAN),
                    new EmptyBorder(8, 12, 8, 12)));
            row.add(LayoutUtil.fixedWidth(key, 82), BorderLayout.WEST);
            row.add(new WrappedText(info[i][1], Theme.font(13, Font.PLAIN), Theme.TEXT, 215), BorderLayout.CENTER);
            rows.add(row);
        }
        card.add(rows, BorderLayout.CENTER);
        return card;
    }

    private JPanel createProgressCard() {
        RoundedPanel card = card();
        int total = task.getSubtasks().size();
        int done = task.getCompletedSubtaskCount();
        JLabel label = new JLabel(total == 0 ? "Progress: belum ada subtask"
                : "Progress: " + done + " / " + total + " subtasks completed");
        label.setFont(Theme.font(13, Font.BOLD));
        label.setForeground(Theme.TEXT);
        card.add(label, BorderLayout.NORTH);
        card.add(new ProgressBar(task.getProgressPercent()), BorderLayout.CENTER);
        return card;
    }

    private JPanel createSubtasksCard() {
        RoundedPanel card = card();
        card.add(sectionTitle("Subtasks"), BorderLayout.NORTH);

        JPanel list = new JPanel(new GridBagLayout());
        list.setBackground(Theme.BG_APP);
        list.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.TAN), new EmptyBorder(6, 10, 6, 10)));
        GridBagConstraints c = columnConstraints();
        int row = 0;
        if (task.getSubtasks().isEmpty()) {
            JLabel empty = new JLabel("Belum ada subtask.");
            empty.setFont(Theme.font(13, Font.PLAIN));
            empty.setForeground(Theme.TEXT_MUTED);
            empty.setBorder(new EmptyBorder(6, 2, 6, 2));
            c.gridy = row++;
            list.add(empty, c);
        }
        for (Subtask subtask : task.getSubtasks()) {
            JCheckBox box = new JCheckBox(subtask.getTitle(), subtask.isDone());
            box.setIcon(new CheckIcon(false));
            box.setSelectedIcon(new CheckIcon(true));
            box.setOpaque(false);
            box.setFocusPainted(false);
            box.setIconTextGap(10);
            box.setFont(Theme.font(13, Font.PLAIN));
            box.setForeground(subtask.isDone() ? Theme.TEXT_MUTED : Theme.TEXT);
            box.setBorder(new EmptyBorder(4, 0, 4, 0));
            box.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            box.addActionListener(event -> toggleSubtask(subtask, box.isSelected()));
            c.gridy = row++;
            list.add(box, c);
        }
        c.gridy = row;
        c.weighty = 1.0;
        JPanel listFiller = new JPanel();
        listFiller.setOpaque(false);
        list.add(listFiller, c);
        card.add(list, BorderLayout.CENTER);

        ActionButton add = new ActionButton("+ Tambah Subtask", Theme.TAN, Theme.TEXT, false);
        add.setPreferredSize(new Dimension(150, 30));
        add.addActionListener(event -> addSubtask());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        south.setOpaque(false);
        south.add(add);
        card.add(south, BorderLayout.SOUTH);
        return card;
    }

    // ---- right column --------------------------------------------------------------------

    private JPanel createCountdownCard() {
        RoundedPanel card = card();
        card.add(sectionTitle("Deadline Countdown"), BorderLayout.NORTH);

        daysValue = bigNumber();
        hoursValue = bigNumber();
        minsValue = bigNumber();
        JPanel numbers = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        numbers.setOpaque(false);
        numbers.add(daysValue);
        numbers.add(unit("days"));
        numbers.add(unit(" : "));
        numbers.add(hoursValue);
        numbers.add(unit("hours"));
        numbers.add(unit(" : "));
        numbers.add(minsValue);
        numbers.add(unit("mins"));

        countdownCaption = new JLabel("Time Left", SwingConstants.CENTER);
        countdownCaption.setFont(Theme.font(12, Font.PLAIN));
        countdownCaption.setForeground(Theme.TEXT_MUTED);
        JPanel body = new JPanel(new BorderLayout(0, 2));
        body.setOpaque(false);
        body.add(numbers, BorderLayout.CENTER);
        body.add(countdownCaption, BorderLayout.SOUTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JLabel bigNumber() {
        JLabel label = new JLabel("0");
        label.setFont(Theme.font(26, Font.PLAIN));
        label.setForeground(Theme.TEXT);
        return label;
    }

    private JLabel unit(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(13, Font.PLAIN));
        label.setForeground(Theme.TEXT);
        return label;
    }

    private JPanel createScoreStatusRow() {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);

        RoundedPanel score = card(14);
        score.add(sectionTitle("Priority Score"), BorderLayout.NORTH);
        PriorityController priority = appController.getPriorityController();
        int value = priority.calculateScore(task, LocalDateTime.now());
        JLabel number = new JLabel("<html><span style='font-size:22px'>" + value
                + "</span> <span style='font-size:13px'>/ 100</span></html>");
        number.setFont(Theme.font(22, Font.PLAIN));
        number.setForeground(Theme.TEXT);
        score.add(number, BorderLayout.CENTER);
        JLabel level = new JLabel(priority.levelFor(value).getLabel());
        level.setFont(Theme.font(12, Font.BOLD));
        level.setForeground(PriorityPanel.colorFor(priority.levelFor(value)));
        score.add(level, BorderLayout.SOUTH);
        row.add(LayoutUtil.fixedWidth(score, 128), BorderLayout.WEST);

        RoundedPanel status = card(14);
        status.add(sectionTitle("Status Management"), BorderLayout.NORTH);
        JComboBox<Task.Status> combo = new JComboBox<>(Task.Status.values());
        styleCombo(combo);
        updating = true;
        combo.setSelectedItem(task.getStatus());
        updating = false;
        combo.addActionListener(event -> {
            if (!updating && combo.getSelectedItem() != null) {
                task.setStatus((Task.Status) combo.getSelectedItem());
                appController.getTaskController().updateTask(task);
            }
        });
        JPanel comboHolder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        comboHolder.setOpaque(false);
        comboHolder.add(combo);
        status.add(comboHolder, BorderLayout.CENTER);
        row.add(status, BorderLayout.CENTER);
        return row;
    }

    private void styleCombo(JComboBox<Task.Status> combo) {
        combo.setFont(Theme.font(13, Font.PLAIN));
        combo.setForeground(Theme.TEXT);
        combo.setBackground(new Color(0xFBF1D8));
        combo.setUI(new BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton(new ArrowIcon());
                arrow.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
                arrow.setContentAreaFilled(false);
                arrow.setFocusPainted(false);
                arrow.setOpaque(false);
                return arrow;
            }
        });
        combo.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 2, 0, Theme.SAGE), new EmptyBorder(2, 8, 2, 2)));
        combo.setPreferredSize(new Dimension(130, 32));
        ListCellRenderer<Task.Status> renderer = (list, value, index, selected, focused) -> {
            JLabel item = new JLabel(value == null ? "" : value.getLabel());
            item.setOpaque(true);
            item.setBorder(new EmptyBorder(4, 8, 4, 8));
            item.setBackground(selected ? Theme.SAGE_LIGHT : new Color(0xFBF1D8));
            item.setForeground(selected ? Theme.WHITE : Theme.TEXT);
            item.setFont(Theme.font(13, Font.PLAIN));
            return item;
        };
        combo.setRenderer(renderer);
    }

    private JPanel createTimeTrackingCard() {
        RoundedPanel card = card();
        card.add(sectionTitle("Time Tracking"), BorderLayout.NORTH);

        trackedLabel = new JLabel();
        trackedLabel.setFont(Theme.font(13, Font.PLAIN));
        trackedLabel.setForeground(Theme.TEXT);
        JPanel body = new JPanel(new GridBagLayout());
        body.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 8, 0);
        body.add(trackedLabel, c);

        boolean running = trackingTask == task;
        ActionButton timer = new ActionButton(running ? "Stop Timer" : "Start Timer",
                running ? Theme.RED : Theme.SAGE, Theme.WHITE, false);
        timer.addActionListener(event -> toggleTracking());
        ActionButton log = new ActionButton("Log Time", Theme.SAGE, Theme.WHITE, false);
        log.addActionListener(event -> logTime());
        c.gridy = 1;
        c.gridwidth = 1;
        c.weightx = 0.5;
        c.insets = new Insets(0, 0, 0, 8);
        body.add(timer, c);
        c.gridx = 1;
        c.insets = new Insets(0, 0, 0, 0);
        body.add(log, c);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JPanel createNotesCard() {
        RoundedPanel card = card();
        card.add(sectionTitle("Notes"), BorderLayout.NORTH);

        JTextArea notes = new JTextArea(task.getNotes(), 4, 20);
        notes.setLineWrap(true);
        notes.setWrapStyleWord(true);
        notes.setFont(Theme.font(13, Font.PLAIN));
        notes.setForeground(Theme.TEXT);
        notes.setBackground(Theme.BG_APP);
        notes.setBorder(new EmptyBorder(8, 10, 8, 10));
        JScrollPane notesScroll = new JScrollPane(notes);
        notesScroll.setBorder(BorderFactory.createLineBorder(Theme.TAN));
        notesScroll.setPreferredSize(new Dimension(100, 90));
        card.add(notesScroll, BorderLayout.CENTER);

        ActionButton save = new ActionButton("Save Note", Theme.SAGE, Theme.WHITE, false);
        save.addActionListener(event -> {
            task.setNotes(notes.getText());
            appController.getTaskController().updateTask(task);
            save.setText("Tersimpan");
            Timer reset = new Timer(1500, done -> save.setText("Save Note"));
            reset.setRepeats(false);
            reset.start();
        });
        card.add(save, BorderLayout.SOUTH);
        return card;
    }

    // ---- behaviour -----------------------------------------------------------------------

    private void toggleSubtask(Subtask subtask, boolean done) {
        subtask.setDone(done);
        if (done && task.getStatus() == Task.Status.NOT_STARTED) {
            task.setStatus(Task.Status.IN_PROGRESS);
        }
        appController.getTaskController().updateTask(task);
        rebuild();
    }

    private void addSubtask() {
        String title = JOptionPane.showInputDialog(this, "Nama subtask:", "Tambah Subtask",
                JOptionPane.PLAIN_MESSAGE);
        if (title != null && !title.isBlank()) {
            task.addSubtask(title.trim());
            appController.getTaskController().updateTask(task);
            rebuild();
        }
    }

    private void toggleTracking() {
        if (trackingTask == task) {
            stopTracking();
        } else {
            if (trackingTask != null) {
                stopTracking();
            }
            trackingTask = task;
            trackingStartMillis = System.currentTimeMillis();
            if (task.getStatus() == Task.Status.NOT_STARTED) {
                task.setStatus(Task.Status.IN_PROGRESS);
            }
            appController.getTaskController().updateTask(task);
        }
        rebuild();
    }

    void stopTracking() {
        if (trackingTask != null) {
            trackingTask.addTrackedSeconds((System.currentTimeMillis() - trackingStartMillis) / 1000);
            appController.getTaskController().updateTask(trackingTask);
            trackingTask = null;
        }
    }

    private void logTime() {
        String input = JOptionPane.showInputDialog(this, "Berapa menit yang ingin dicatat?", "Log Time",
                JOptionPane.PLAIN_MESSAGE);
        if (input == null || input.isBlank()) {
            return;
        }
        try {
            int minutes = Integer.parseInt(input.trim());
            if (minutes <= 0) {
                throw new NumberFormatException();
            }
            task.addTrackedSeconds(minutes * 60L);
            appController.getTaskController().updateTask(task);
            rebuild();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Masukkan angka menit yang valid (lebih dari 0).",
                    "Log Time", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void editTask() {
        if (TaskEditDialog.show(this, appController, task) != null) {
            rebuild();
        }
    }

    private void tickClock() {
        if (task == null || daysValue == null) {
            return;
        }
        if (task.getDueDate() == null) {
            daysValue.setText("-");
            hoursValue.setText("-");
            minsValue.setText("-");
            countdownCaption.setText("Tanpa deadline");
        } else {
            Duration left = Duration.between(LocalDateTime.now(), task.getDueDate());
            boolean overdue = left.isNegative();
            Duration shown = left.abs();
            daysValue.setText(String.valueOf(shown.toDays()));
            hoursValue.setText(String.valueOf(shown.toHoursPart()));
            minsValue.setText(String.valueOf(shown.toMinutesPart()));
            Color color = overdue ? Theme.RED : Theme.TEXT;
            daysValue.setForeground(color);
            hoursValue.setForeground(color);
            minsValue.setForeground(color);
            countdownCaption.setText(overdue ? "Overdue" : "Time Left");
            countdownCaption.setForeground(overdue ? Theme.RED : Theme.TEXT_MUTED);
        }
        if (trackedLabel != null) {
            long seconds = task.getTrackedSeconds();
            boolean running = trackingTask == task;
            if (running) {
                seconds += (System.currentTimeMillis() - trackingStartMillis) / 1000;
            }
            trackedLabel.setText("Total Time Tracked: " + seconds / 3600 + " hours "
                    + (seconds % 3600) / 60 + " mins" + (running ? "  \u25CF tracking" : ""));
        }
    }

    // ---- painted components --------------------------------------------------------------

    private static void hints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
    }

    /** Rounded progress bar with the percentage printed on it. */
    private static class ProgressBar extends JComponent {
        private final int percent;

        ProgressBar(int percent) {
            this.percent = Math.max(0, Math.min(100, percent));
            setPreferredSize(new Dimension(100, 24));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            hints(g);
            int width = getWidth() - 1;
            int height = getHeight() - 1;
            g.setColor(new Color(0xE4DDCB));
            g.fillRoundRect(0, 0, width, height, 12, 12);
            if (percent > 0) {
                g.setColor(Theme.SAGE_LIGHT);
                g.fillRoundRect(0, 0, Math.max(height, width * percent / 100), height, 12, 12);
            }
            g.setFont(Theme.font(12, Font.BOLD));
            String text = percent + "% Complete";
            g.setColor(percent > 45 ? Theme.WHITE : Theme.TEXT);
            int textX = percent > 45 ? Math.max(8, width * percent / 200 - g.getFontMetrics().stringWidth(text) / 2)
                    : width * percent / 100 + 10;
            g.drawString(text, textX,
                    (height + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2 + 1);
            g.dispose();
        }
    }

    private static class CheckIcon implements Icon {
        private final boolean checked;

        CheckIcon(boolean checked) {
            this.checked = checked;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            hints(g);
            if (checked) {
                g.setColor(Theme.SAGE_LIGHT);
                g.fillRoundRect(x, y, 17, 17, 5, 5);
                g.setColor(Theme.WHITE);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawLine(x + 4, y + 9, x + 7, y + 12);
                g.drawLine(x + 7, y + 12, x + 13, y + 5);
            } else {
                g.setColor(Theme.CARD);
                g.fillRoundRect(x, y, 17, 17, 5, 5);
                g.setColor(Theme.TAN.darker());
                g.setStroke(new BasicStroke(1.4f));
                g.drawRoundRect(x, y, 16, 16, 5, 5);
            }
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }
    }

    /** Small white left-pointing arrow for the back button. */
    private static class BackArrowIcon implements Icon {
        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            hints(g);
            g.setColor(Theme.WHITE);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(x + 13, y + 8, x + 2, y + 8);
            g.drawLine(x + 2, y + 8, x + 7, y + 3);
            g.drawLine(x + 2, y + 8, x + 7, y + 13);
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return 15;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }
    }

    private static class ArrowIcon implements Icon {
        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            hints(g);
            g.setColor(Theme.SAGE);
            g.fillPolygon(new int[] {x, x + 8, x + 4}, new int[] {y + 2, y + 2, y + 7}, 3);
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return 10;
        }

        @Override
        public int getIconHeight() {
            return 10;
        }
    }
}