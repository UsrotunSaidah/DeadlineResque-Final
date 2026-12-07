package com.deadlinerescue.view;

import com.deadlinerescue.controller.AppController;
import com.deadlinerescue.model.FocusSession;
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
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicToggleButtonUI;

/** Productivity statistics based on current tasks and completed focus sessions. */
public class StatisticsPanel extends JPanel {
    private static final Color GREEN = new Color(0x6B8F71);
    private static final Color GREEN_LIGHT = new Color(0xDDE9D7);
    private static final Color BLUE = new Color(0x4C7A9C);
    private static final Color BLUE_LIGHT = new Color(0xD7E5F0);
    private static final Color ORANGE = new Color(0xC98236);
    private static final Color ORANGE_LIGHT = new Color(0xF8E3C9);
    private static final Color RED = new Color(0xC0504D);
    private static final Color RED_LIGHT = new Color(0xF5D2C9);
    private static final Color MUTED = new Color(0x7A7466);
    private static final Color GRID = new Color(0xE8E1D4);
    private static final Locale INDONESIAN = Locale.forLanguageTag("id-ID");
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d MMM", INDONESIAN);
    private static final DateTimeFormatter FULL_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", INDONESIAN);

    private final AppController appController;
    private final Consumer<Task.Priority> priorityOpener;
    private final Consumer<TaskListPanel.Filter> taskFilterListener;
    private final JScrollPane scroll = new JScrollPane();
    private Range selectedRange = Range.WEEK;

    private enum Range {
        DAY("Harian"),
        WEEK("Mingguan"),
        MONTH("Bulanan");

        private final String label;

        Range(String label) {
            this.label = label;
        }
    }

    private enum SummaryIcon {
        TASKS,
        COMPLETED,
        OVERDUE,
        RATE
    }

    public StatisticsPanel(AppController appController) {
        this(appController, priority -> { }, filter -> { });
    }

    public StatisticsPanel(AppController appController, Consumer<Task.Priority> priorityOpener) {
        this(appController, priorityOpener, filter -> { });
    }

    public StatisticsPanel(AppController appController, Consumer<Task.Priority> priorityOpener,
                           Consumer<TaskListPanel.Filter> taskFilterListener) {
        this.appController = appController;
        this.priorityOpener = priorityOpener;
        this.taskFilterListener = taskFilterListener;
        setLayout(new BorderLayout());
        setBackground(Theme.BG_APP);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(Theme.BG_APP);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        LocalDateTime now = LocalDateTime.now();
        List<Task> tasks = appController.getTaskController().getTasks();
        List<FocusSession> sessions = appController.getFocusManager().getHistory();
        Statistics statistics = calculateStatistics(tasks, sessions, now);

        JPanel content = new JPanel();
        content.setOpaque(true);
        content.setBackground(Theme.BG_APP);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(new EmptyBorder(15, 18, 15, 18));
        content.add(createHeader(now.toLocalDate()));
        content.add(Box.createVerticalStrut(12));
        content.add(createSummaryRow(statistics));
        content.add(Box.createVerticalStrut(12));
        content.add(createChartRow(statistics));
        content.add(Box.createVerticalStrut(12));
        content.add(createDetailsRow(statistics));
        content.add(Box.createVerticalStrut(2));
        scroll.setViewportView(content);
        revalidate();
        repaint();
    }

    private JPanel createHeader(LocalDate today) {
        JPanel header = new JPanel(new BorderLayout(12, 4));
        header.setOpaque(false);
        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        JLabel title = label("Statistics", 20, Font.BOLD, Theme.TEXT);
        JLabel subtitle = label("Pantau perkembangan tugas dan waktu fokusmu.", 10, Font.PLAIN, MUTED);
        JLabel dates = label(dateRangeText(today), 9, Font.PLAIN, MUTED);
        titleBlock.add(title);
        titleBlock.add(Box.createVerticalStrut(2));
        titleBlock.add(subtitle);
        titleBlock.add(Box.createVerticalStrut(3));
        titleBlock.add(dates);
        header.add(titleBlock, BorderLayout.CENTER);
        header.add(createRangeSelector(), BorderLayout.EAST);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        return header;
    }

    private JPanel createRangeSelector() {
        JPanel selector = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        selector.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (Range range : Range.values()) {
            JToggleButton button = new JToggleButton(range.label);
            button.setUI(new BasicToggleButtonUI());
            button.setFont(Theme.font(9, Font.BOLD));
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(7, 10, 7, 10));
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.setOpaque(true);
            button.setSelected(range == selectedRange);
            styleRangeButton(button);
            button.addChangeListener(event -> styleRangeButton(button));
            button.addActionListener(event -> {
                selectedRange = range;
                refresh();
            });
            group.add(button);
            selector.add(button);
        }
        return selector;
    }

    private void styleRangeButton(JToggleButton button) {
        button.setBackground(button.isSelected() ? GREEN : new Color(0xEDE6D3));
        button.setForeground(button.isSelected() ? Color.WHITE : Theme.TEXT);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(button.isSelected() ? GREEN : new Color(0xEDE6D3), 1, true),
                new EmptyBorder(5, 9, 5, 9)));
    }

    private String dateRangeText(LocalDate today) {
        if (selectedRange == Range.DAY) {
            return today.format(FULL_DATE);
        }
        if (selectedRange == Range.WEEK) {
            LocalDate start = weekStart(today);
            return start.format(SHORT_DATE) + " - " + start.plusDays(6).format(FULL_DATE);
        }
        LocalDate start = today.withDayOfMonth(1);
        LocalDate end = today.withDayOfMonth(today.lengthOfMonth());
        return start.format(SHORT_DATE) + " - " + end.format(FULL_DATE);
    }

    private JPanel createSummaryRow(Statistics statistics) {
        JPanel row = new JPanel(new GridLayout(1, 4, 10, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(740, 74));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 74));
        row.add(summaryCard("Total Tugas", Integer.toString(statistics.totalTasks),
                "Semua tugas terdaftar", GREEN_LIGHT, GREEN, SummaryIcon.TASKS,
                TaskListPanel.Filter.ALL));
        row.add(summaryCard("Selesai", Integer.toString(statistics.completedTasks),
                statistics.completionRate + "% dari semua tugas", BLUE_LIGHT, BLUE, SummaryIcon.COMPLETED,
                TaskListPanel.Filter.COMPLETED));
        row.add(summaryCard("Overdue", Integer.toString(statistics.overdueTasks),
                statistics.overdueTasks == 0 ? "Tidak ada tugas terlambat" : "Perlu segera dikerjakan",
                RED_LIGHT, RED, SummaryIcon.OVERDUE, TaskListPanel.Filter.OVERDUE));
        row.add(summaryCard("Completion Rate", statistics.completionRate + "%",
                statistics.completedTasks + " dari " + statistics.totalTasks + " tugas",
                ORANGE_LIGHT, new Color(0x6B3A1E), SummaryIcon.RATE, TaskListPanel.Filter.COMPLETED));
        return row;
    }

    private JPanel summaryCard(String title, String value, String note, Color background, Color accent,
                               SummaryIcon iconType, TaskListPanel.Filter filter) {
        RoundedPanel card = new RoundedPanel(background, 15);
        card.setLayout(new BorderLayout(8, 0));
        card.setBorder(new EmptyBorder(9, 10, 8, 10));
        card.setPreferredSize(new Dimension(170, 74));
        JPanel iconTile = new RoundedPanel(new Color(255, 255, 255, 170), 10, false);
        iconTile.setLayout(new java.awt.GridBagLayout());
        iconTile.setBorder(new EmptyBorder(5, 5, 5, 5));
        iconTile.setPreferredSize(new Dimension(32, 32));
        Icon icon = summaryIcon(iconType, accent);
        iconTile.add(new JLabel(icon));
        JPanel iconHolder = new JPanel(new java.awt.GridBagLayout());
        iconHolder.setOpaque(false);
        iconHolder.add(iconTile);
        card.add(iconHolder, BorderLayout.WEST);

        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        copy.add(label(value, 20, Font.BOLD, accent.darker()));
        copy.add(label(title, 10, Font.BOLD, Theme.TEXT));
        copy.add(Box.createVerticalStrut(2));
        copy.add(label(note, 9, Font.PLAIN, MUTED));
        card.add(copy, BorderLayout.CENTER);
        MouseAdapter click = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                taskFilterListener.accept(filter);
            }
        };
        attachClick(card, click, "Klik untuk melihat tugas terkait di halaman Tasks");
        return card;
    }

    private Icon summaryIcon(SummaryIcon type, Color color) {
        return new Icon() {
            @Override
            public int getIconWidth() {
                return 24;
            }

            @Override
            public int getIconHeight() {
                return 24;
            }

            @Override
            public void paintIcon(Component component, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.translate(x, y);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(color);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                switch (type) {
                    case TASKS:
                        g.drawRoundRect(4, 2, 16, 20, 4, 4);
                        g.fillOval(7, 6, 2, 2);
                        g.fillOval(7, 11, 2, 2);
                        g.fillOval(7, 16, 2, 2);
                        g.drawLine(12, 7, 17, 7);
                        g.drawLine(12, 12, 17, 12);
                        g.drawLine(12, 17, 17, 17);
                        break;
                    case COMPLETED:
                        g.drawOval(2, 2, 20, 20);
                        g.drawLine(7, 12, 10, 15);
                        g.drawLine(10, 15, 17, 8);
                        break;
                    case OVERDUE:
                        g.drawLine(12, 2, 22, 21);
                        g.drawLine(22, 21, 2, 21);
                        g.drawLine(2, 21, 12, 2);
                        g.drawLine(12, 8, 12, 14);
                        g.fillOval(11, 17, 2, 2);
                        break;
                    case RATE:
                        g.drawLine(4, 18, 9, 12);
                        g.drawLine(9, 12, 13, 15);
                        g.drawLine(13, 15, 20, 6);
                        g.drawLine(15, 6, 20, 6);
                        g.drawLine(20, 6, 20, 11);
                        break;
                    default:
                        throw new IllegalStateException("Unsupported statistics icon: " + type);
                }
                g.dispose();
            }
        };
    }

    private JPanel createChartRow(Statistics statistics) {
        JPanel row = new JPanel(new GridLayout(1, 2, 12, 0));
        row.setOpaque(false);
        row.setPreferredSize(new Dimension(740, 208));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 208));
        row.add(chartCard("Productivity Chart", productivitySubtitle(),
                new BarChart(statistics.bucketLabels, statistics.completedByBucket, GREEN)));
        row.add(chartCard("Focus Time Chart", focusSubtitle(statistics),
                new BarChart(statistics.bucketLabels, statistics.focusMinutesByBucket, ORANGE)));
        return row;
    }

    private String productivitySubtitle() {
        return selectedRange == Range.DAY ? "Tugas selesai per jam" : "Tugas selesai per hari";
    }

    private String focusSubtitle(Statistics statistics) {
        return "Total " + formatMinutes(statistics.focusMinutes) + " fokus";
    }

    private JPanel chartCard(String title, String subtitle, JPanel chart) {
        RoundedPanel card = new RoundedPanel(Theme.CARD, 15);
        card.setLayout(new BorderLayout(4, 5));
        card.setBorder(new EmptyBorder(13, 14, 11, 14));
        JPanel heading = new JPanel(new BorderLayout(6, 0));
        heading.setOpaque(false);
        heading.add(label(title, 11, Font.BOLD, Theme.TEXT), BorderLayout.WEST);
        heading.add(label(subtitle, 9, Font.PLAIN, MUTED), BorderLayout.EAST);
        card.add(heading, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private JPanel createDetailsRow(Statistics statistics) {
        JPanel row = new JPanel(new GridLayout(1, 3, 10, 0));
        row.setOpaque(false);
        JPanel distribution = createDistributionCard(statistics);
        JPanel deadline = createDeadlineCard(statistics);
        JPanel insights = createInsightsCard(statistics);
        int height = Math.max(distribution.getPreferredSize().height,
                Math.max(deadline.getPreferredSize().height, insights.getPreferredSize().height));
        row.setPreferredSize(new Dimension(740, height));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        row.add(distribution);
        row.add(deadline);
        row.add(insights);
        return row;
    }

    private JPanel createDistributionCard(Statistics statistics) {
        RoundedPanel card = detailsCard("Task Distribution");
        JPanel distribution = new JPanel(new BorderLayout(7, 0));
        distribution.setOpaque(false);
        distribution.setPreferredSize(new Dimension(260, 100));
        distribution.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        DonutChart donut = new DonutChart(
                new int[] {statistics.completedTasks, statistics.inProgressTasks,
                    statistics.overdueTasks, statistics.notStartedTasks},
                new Color[] {GREEN, ORANGE, RED, new Color(0xD8CFBD)},
                Integer.toString(statistics.totalTasks), "tugas");
        donut.setPreferredSize(new Dimension(88, 88));
        distribution.add(donut, BorderLayout.WEST);
        JPanel legend = new JPanel();
        legend.setOpaque(false);
        legend.setLayout(new BoxLayout(legend, BoxLayout.Y_AXIS));
        legend.add(legendRow("Selesai", statistics.completedTasks, GREEN));
        legend.add(legendRow("Berjalan", statistics.inProgressTasks, ORANGE));
        legend.add(legendRow("Overdue", statistics.overdueTasks, RED));
        distribution.add(legend, BorderLayout.CENTER);

        JPanel priorities = new JPanel();
        priorities.setOpaque(false);
        priorities.setLayout(new BoxLayout(priorities, BoxLayout.Y_AXIS));
        priorities.setAlignmentX(LEFT_ALIGNMENT);
        priorities.add(label("BERDASARKAN PRIORITAS", 9, Font.BOLD, MUTED));
        priorities.add(Box.createVerticalStrut(4));
        priorities.add(priorityBar("High", statistics.highPriority, RED, Task.Priority.HIGH));
        priorities.add(priorityBar("Medium", statistics.mediumPriority, ORANGE, Task.Priority.MEDIUM));
        priorities.add(priorityBar("Low", statistics.lowPriority, GREEN, Task.Priority.LOW));
        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);
        content.add(distribution, BorderLayout.NORTH);
        content.add(priorities, BorderLayout.CENTER);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel createDeadlineCard(Statistics statistics) {
        RoundedPanel card = detailsCard("Deadline Performance");
        JPanel summary = new JPanel(new BorderLayout(7, 0));
        summary.setOpaque(false);
        String percentage = statistics.trackableCompletedTasks == 0
                ? "--%" : statistics.onTimeRate + "%";
        DonutChart donut = new DonutChart(
                new int[] {statistics.onTimeTasks, statistics.lateCompletedTasks},
                new Color[] {GREEN, RED}, percentage, "tepat waktu");
        donut.setPreferredSize(new Dimension(88, 88));
        summary.add(donut, BorderLayout.WEST);
        String performanceText = statistics.trackableCompletedTasks == 0
                ? "Performa deadline akan tercatat setelah tugas selesai."
                : statistics.onTimeTasks + " dari " + statistics.trackableCompletedTasks
                    + " tugas selesai sebelum jatuh tempo.";
        summary.add(wrappedLabel(performanceText, 9, Theme.TEXT, 135), BorderLayout.CENTER);

        JPanel recent = new JPanel();
        recent.setOpaque(false);
        recent.setLayout(new BoxLayout(recent, BoxLayout.Y_AXIS));
        recent.setAlignmentX(LEFT_ALIGNMENT);
        recent.add(detailSeparator());
        recent.add(Box.createVerticalStrut(7));
        List<Task> recentTasks = new ArrayList<>(statistics.trackableTasks);
        recentTasks.sort(Comparator.comparing(Task::getCompletedAt).reversed());
        if (recentTasks.isEmpty()) {
            recent.add(wrappedLabel("Belum ada tugas selesai dengan deadline tercatat.", 9, MUTED, 190));
        } else {
            List<Task> visibleTasks = recentTasks.subList(0, Math.min(3, recentTasks.size()));
            for (int i = 0; i < visibleTasks.size(); i++) {
                Task task = visibleTasks.get(i);
                DeadlineStatus status = deadlineStatus(task);
                recent.add(deadlineTaskRow(task.getTitle(), status.description, status.label,
                        status.background, status.foreground));
                if (i < visibleTasks.size() - 1) {
                    recent.add(deadlineSeparator());
                }
            }
        }
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setOpaque(false);
        content.add(summary, BorderLayout.NORTH);
        content.add(recent, BorderLayout.CENTER);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JPanel detailSeparator() {
        JPanel separator = new JPanel();
        separator.setBackground(new Color(0xEEE6D7));
        separator.setPreferredSize(new Dimension(1, 1));
        separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return separator;
    }

    private JPanel createInsightsCard(Statistics statistics) {
        RoundedPanel card = detailsCard("Productivity Insights");
        JPanel insights = new JPanel();
        insights.setOpaque(false);
        insights.setLayout(new BoxLayout(insights, BoxLayout.Y_AXIS));
        insights.add(insight("Evaluasi",
                statistics.completedTasks == 0
                        ? "Belum ada tugas selesai. Mulai dari satu tugas kecil."
                        : "Kamu telah menyelesaikan " + statistics.completedTasks
                            + " tugas. Pertahankan ritme itu.",
                IconFactory.Type.CHECK, GREEN));
        insights.add(Box.createVerticalStrut(6));
        String deadlineInsight = statistics.overdueTasks == 0
                ? "Tidak ada tugas overdue. Pertahankan jadwalmu."
                : statistics.overdueTasks + " tugas overdue. Prioritaskan: "
                    + firstOverdueTitle(statistics.tasks) + ".";
        insights.add(insight("Perlu perhatian", deadlineInsight, IconFactory.Type.PRIORITY,
                statistics.overdueTasks == 0 ? GREEN : RED));
        insights.add(Box.createVerticalStrut(6));
        String focusInsight = statistics.focusMinutes == 0
                ? "Coba sesi fokus 25 menit untuk mulai membangun kebiasaan."
                : "Kamu fokus " + formatMinutes(statistics.focusMinutes)
                    + " pada periode ini. Jaga keseimbangan dengan istirahat.";
        insights.add(insight("Rekomendasi", focusInsight, IconFactory.Type.FOCUS, BLUE));
        card.add(insights, BorderLayout.CENTER);
        return card;
    }

    private RoundedPanel detailsCard(String title) {
        RoundedPanel card = new RoundedPanel(Theme.CARD, 15);
        card.setLayout(new BorderLayout(0, 7));
        card.setBorder(new EmptyBorder(13, 13, 12, 13));
        card.add(label(title, 13, Font.BOLD, Theme.TEXT), BorderLayout.NORTH);
        return card;
    }

    private JPanel legendRow(String title, int count, Color color) {
        JPanel row = new JPanel(new BorderLayout(5, 0));
        row.setOpaque(false);
        JComponent dot = new ColorDot(color);
        row.add(dot, BorderLayout.WEST);
        row.add(label(title, 10, Font.PLAIN, MUTED), BorderLayout.CENTER);
        row.add(label(Integer.toString(count), 10, Font.BOLD, Theme.TEXT), BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 17));
        return row;
    }

    private JPanel priorityBar(String title, int count, Color color, Task.Priority priority) {
        JPanel row = new JPanel(new BorderLayout(5, 2));
        row.setOpaque(false);
        JLabel name = label(title, 10, Font.PLAIN, Theme.TEXT);
        JLabel value = label(count + " tugas", 9, Font.PLAIN, MUTED);
        JPanel labels = new JPanel(new BorderLayout());
        labels.setOpaque(false);
        labels.add(name, BorderLayout.WEST);
        labels.add(value, BorderLayout.EAST);
        JPanel track = new JPanel(new BorderLayout());
        track.setOpaque(true);
        track.setBackground(new Color(0xE8E1D4));
        track.setPreferredSize(new Dimension(100, 4));
        int max = Math.max(1, appController.getTaskController().getTasks().size());
        JPanel fill = new JPanel();
        fill.setBackground(color);
        fill.setPreferredSize(new Dimension(count == 0 ? 0 : Math.max(3, (int) (100.0 * count / max)), 4));
        track.add(fill, BorderLayout.WEST);
        row.add(labels, BorderLayout.NORTH);
        row.add(track, BorderLayout.SOUTH);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        makePriorityBarClickable(row, priority, title);
        return row;
    }

    private void makePriorityBarClickable(JPanel row, Task.Priority priority, String title) {
        MouseAdapter click = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                priorityOpener.accept(priority);
            }
        };
        attachClick(row, click, "Klik untuk melihat tugas " + title + " di Priority Center");
    }

    private void attachClick(Component component, MouseAdapter click, String tooltip) {
        component.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        if (component instanceof JComponent) {
            ((JComponent) component).setToolTipText(tooltip);
        }
        component.addMouseListener(click);
        if (component instanceof java.awt.Container) {
            for (Component child : ((java.awt.Container) component).getComponents()) {
                attachClick(child, click, tooltip);
            }
        }
    }

    private JPanel deadlineTaskRow(String title, String description, String status,
                                   Color background, Color foreground) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(6, 0, 6, 0));
        row.setAlignmentX(LEFT_ALIGNMENT);
        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        copy.setAlignmentX(LEFT_ALIGNMENT);
        copy.add(label(title, 10, Font.BOLD, Theme.TEXT));
        copy.add(Box.createVerticalStrut(2));
        copy.add(label(description, 9, Font.PLAIN, MUTED));
        row.add(copy, BorderLayout.CENTER);
        JPanel pillHolder = new JPanel(new java.awt.GridBagLayout());
        pillHolder.setOpaque(false);
        pillHolder.add(new StatusPill(status, background, foreground));
        row.add(pillHolder, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        row.setPreferredSize(new Dimension(220, 48));
        return row;
    }

    private JPanel deadlineSeparator() {
        JPanel separator = new JPanel();
        separator.setBackground(new Color(0xEEE6D7));
        separator.setPreferredSize(new Dimension(1, 1));
        separator.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return separator;
    }

    private DeadlineStatus deadlineStatus(Task task) {
        LocalDate completed = task.getCompletedAt().toLocalDate();
        LocalDate due = task.getDueDate().toLocalDate();
        if (task.getCompletedAt().isAfter(task.getDueDate())) {
            long daysLate = Math.max(0, ChronoUnit.DAYS.between(due, completed));
            String description = daysLate == 0 ? "Selesai setelah tenggat"
                    : "Selesai " + daysLate + " hari setelah tenggat";
            return new DeadlineStatus("Terlambat", description, RED_LIGHT, RED);
        }
        long daysEarly = Math.max(0, ChronoUnit.DAYS.between(completed, due));
        if (daysEarly == 0) {
            return new DeadlineStatus("Tepat waktu", "Selesai tepat di tenggat", BLUE_LIGHT, BLUE);
        }
        return new DeadlineStatus("Lebih awal", "Selesai " + daysEarly + " hari lebih awal",
                GREEN_LIGHT, GREEN);
    }

    private JPanel insight(String title, String description, IconFactory.Type type, Color accent) {
        RoundedPanel panel = new RoundedPanel(new Color(0xF5F1E6), 11, false);
        panel.setLayout(new BorderLayout(6, 0));
        panel.setBorder(new EmptyBorder(7, 8, 7, 8));
        JPanel icon = new RoundedPanel(Color.WHITE, 9, false);
        icon.setLayout(new java.awt.GridBagLayout());
        icon.setBorder(new EmptyBorder(4, 4, 4, 4));
        icon.setPreferredSize(new Dimension(25, 25));
        icon.add(new JLabel(IconFactory.icon(type, accent)));
        JPanel iconHolder = new JPanel(new java.awt.GridBagLayout());
        iconHolder.setOpaque(false);
        iconHolder.add(icon);
        panel.add(iconHolder, BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(label(title, 10, Font.BOLD, Theme.TEXT));
        text.add(wrappedLabel(description, 9, MUTED, 195));
        panel.add(text, BorderLayout.CENTER);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        panel.setPreferredSize(new Dimension(190, 60));
        return panel;
    }

    private JLabel wrappedLabel(String text, int size, Color color, int width) {
        JLabel label = new JLabel("<html><div style='width: " + width + "px;'>"
                + escapeHtml(text) + "</div></html>");
        label.setFont(Theme.font(size, Font.PLAIN));
        label.setForeground(color);
        return label;
    }

    private String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private String firstOverdueTitle(List<Task> tasks) {
        return tasks.stream()
                .filter(task -> isOverdue(task, LocalDateTime.now()))
                .min(Comparator.comparing(Task::getDueDate))
                .map(Task::getTitle)
                .orElse("tugas terdekat");
    }

    private Statistics calculateStatistics(List<Task> tasks, List<FocusSession> sessions, LocalDateTime now) {
        Statistics statistics = new Statistics();
        statistics.tasks = tasks;
        statistics.totalTasks = tasks.size();
        statistics.completedTasks = (int) tasks.stream().filter(Task::isCompleted).count();
        statistics.overdueTasks = (int) tasks.stream().filter(task -> isOverdue(task, now)).count();
        statistics.inProgressTasks = (int) tasks.stream()
                .filter(task -> !task.isCompleted())
                .filter(task -> !isOverdue(task, now))
                .filter(task -> task.getStatus() == Task.Status.IN_PROGRESS)
                .count();
        statistics.notStartedTasks = Math.max(0, statistics.totalTasks - statistics.completedTasks
                - statistics.overdueTasks - statistics.inProgressTasks);
        statistics.completionRate = statistics.totalTasks == 0 ? 0
                : (int) Math.round(statistics.completedTasks * 100.0 / statistics.totalTasks);
        statistics.highPriority = countPriority(tasks, Task.Priority.HIGH);
        statistics.mediumPriority = countPriority(tasks, Task.Priority.MEDIUM);
        statistics.lowPriority = countPriority(tasks, Task.Priority.LOW);

        statistics.trackableTasks = tasks.stream()
                .filter(Task::isCompleted)
                .filter(task -> task.getDueDate() != null && task.getCompletedAt() != null)
                .toList();
        statistics.trackableCompletedTasks = statistics.trackableTasks.size();
        statistics.onTimeTasks = (int) statistics.trackableTasks.stream()
                .filter(task -> !task.getCompletedAt().isAfter(task.getDueDate()))
                .count();
        statistics.lateCompletedTasks = statistics.trackableCompletedTasks - statistics.onTimeTasks;
        statistics.onTimeRate = statistics.trackableCompletedTasks == 0 ? 0
                : (int) Math.round(statistics.onTimeTasks * 100.0 / statistics.trackableCompletedTasks);
        List<Bucket> buckets = createBuckets(now.toLocalDate());
        statistics.bucketLabels = buckets.stream().map(bucket -> bucket.label).toList();
        statistics.completedByBucket = new int[buckets.size()];
        statistics.focusMinutesByBucket = new int[buckets.size()];
        for (int i = 0; i < buckets.size(); i++) {
            Bucket bucket = buckets.get(i);
            statistics.completedByBucket[i] = (int) tasks.stream()
                    .filter(Task::isCompleted)
                    .filter(task -> task.getCompletedAt() != null)
                    .filter(task -> isInBucket(task.getCompletedAt(), bucket))
                    .count();
            for (FocusSession session : sessions) {
                if (session.getStartTime() != null && isInBucket(session.getStartTime(), bucket)) {
                    statistics.focusMinutesByBucket[i] += session.getDurationMinutes();
                    statistics.focusMinutes += session.getDurationMinutes();
                }
            }
        }
        return statistics;
    }

    private List<Bucket> createBuckets(LocalDate today) {
        List<Bucket> buckets = new ArrayList<>();
        if (selectedRange == Range.DAY) {
            for (int hour = 0; hour < 24; hour += 4) {
                LocalDateTime start = today.atStartOfDay().plusHours(hour);
                buckets.add(new Bucket(String.format("%02d", hour), start, start.plusHours(4)));
            }
        } else if (selectedRange == Range.WEEK) {
            LocalDate start = weekStart(today);
            DateTimeFormatter dayFormat = DateTimeFormatter.ofPattern("EEE", INDONESIAN);
            for (int offset = 0; offset < 7; offset++) {
                LocalDate date = start.plusDays(offset);
                String label = date.equals(today) ? "Hari ini"
                        : capitalize(date.format(dayFormat).replace(".", ""));
                buckets.add(new Bucket(label, date.atStartOfDay(), date.plusDays(1).atStartOfDay()));
            }
        } else {
            LocalDate first = today.withDayOfMonth(1);
            for (int day = 1; day <= today.lengthOfMonth(); day += 7) {
                LocalDate start = first.withDayOfMonth(day);
                LocalDate end = first.withDayOfMonth(Math.min(day + 6, today.lengthOfMonth()));
                buckets.add(new Bucket(day + "-" + end.getDayOfMonth(), start.atStartOfDay(),
                        end.plusDays(1).atStartOfDay()));
            }
        }
        return buckets;
    }

    private String capitalize(String text) {
        if (text.isEmpty()) {
            return text;
        }
        return text.substring(0, 1).toUpperCase(INDONESIAN) + text.substring(1);
    }

    private LocalDate weekStart(LocalDate date) {
        int daysFromSunday = date.getDayOfWeek() == DayOfWeek.SUNDAY
                ? 0 : date.getDayOfWeek().getValue();
        return date.minusDays(daysFromSunday);
    }

    private boolean isInBucket(LocalDateTime dateTime, Bucket bucket) {
        return !dateTime.isBefore(bucket.start) && dateTime.isBefore(bucket.end);
    }

    private boolean isOverdue(Task task, LocalDateTime now) {
        return !task.isCompleted() && task.getDueDate() != null && task.getDueDate().isBefore(now);
    }

    private int countPriority(List<Task> tasks, Task.Priority priority) {
        return (int) tasks.stream().filter(task -> task.getPriority() == priority).count();
    }

    private JLabel label(String text, int size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(size, style));
        label.setForeground(color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private String formatMinutes(int minutes) {
        if (minutes >= 60) {
            return (minutes / 60) + "j " + (minutes % 60) + "mnt";
        }
        return minutes + " mnt";
    }

    private static final class Statistics {
        private List<Task> tasks = List.of();
        private List<Task> trackableTasks = List.of();
        private int totalTasks;
        private int completedTasks;
        private int inProgressTasks;
        private int overdueTasks;
        private int notStartedTasks;
        private int completionRate;
        private int highPriority;
        private int mediumPriority;
        private int lowPriority;
        private int trackableCompletedTasks;
        private int onTimeTasks;
        private int lateCompletedTasks;
        private int onTimeRate;
        private int focusMinutes;
        private int[] completedByBucket = new int[0];
        private int[] focusMinutesByBucket = new int[0];
        private List<String> bucketLabels = List.of();
    }

    private static final class Bucket {
        private final String label;
        private final LocalDateTime start;
        private final LocalDateTime end;

        private Bucket(String label, LocalDateTime start, LocalDateTime end) {
            this.label = label;
            this.start = start;
            this.end = end;
        }
    }

    private static final class DeadlineStatus {
        private final String label;
        private final String description;
        private final Color background;
        private final Color foreground;

        private DeadlineStatus(String label, String description, Color background, Color foreground) {
            this.label = label;
            this.description = description;
            this.background = background;
            this.foreground = foreground;
        }
    }

    private static final class StatusPill extends JPanel {
        private final Color background;

        private StatusPill(String text, Color background, Color foreground) {
            this.background = background;
            setOpaque(false);
            setLayout(new java.awt.GridBagLayout());
            setBorder(new EmptyBorder(4, 10, 4, 10));
            JLabel label = new JLabel(text);
            label.setFont(Theme.font(9, Font.BOLD));
            label.setForeground(foreground);
            add(label);
            setPreferredSize(new Dimension(82, 25));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(background);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class ColorDot extends JComponent {
        private final Color color;

        private ColorDot(Color color) {
            this.color = color;
            setPreferredSize(new Dimension(9, 9));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int diameter = Math.min(7, Math.min(getWidth(), getHeight()));
            g.setColor(color);
            g.fillOval((getWidth() - diameter) / 2, (getHeight() - diameter) / 2, diameter, diameter);
            g.dispose();
        }
    }

    private static final class BarChart extends JPanel {
        private final List<String> labels;
        private final int[] values;
        private final Color barColor;

        private BarChart(List<String> labels, int[] values, Color barColor) {
            this.labels = labels;
            this.values = values;
            this.barColor = barColor;
            setOpaque(false);
            setPreferredSize(new Dimension(340, 170));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int left = 25;
            int right = 6;
            int top = 14;
            int bottom = 25;
            int plotWidth = Math.max(1, getWidth() - left - right);
            int plotHeight = Math.max(1, getHeight() - top - bottom);
            int maximum = 0;
            for (int value : values) {
                maximum = Math.max(maximum, value);
            }
            int scaleMaximum = Math.max(1, maximum);
            int divisions = maximum <= 2 ? 1 : 2;
            g.setFont(Theme.font(9, Font.PLAIN));
            for (int line = 0; line <= divisions; line++) {
                int y = top + plotHeight - line * plotHeight / divisions;
                g.setColor(GRID);
                g.drawLine(left, y, left + plotWidth, y);
                int mark = scaleMaximum * line / divisions;
                if (line == 0 || mark != scaleMaximum * (line - 1) / divisions) {
                    g.setColor(MUTED);
                    g.drawString(Integer.toString(mark), 2, y + 3);
                }
            }
            if (maximum == 0 || values.length == 0) {
                g.setColor(MUTED);
                String empty = "Belum ada data pada periode ini";
                int emptyWidth = g.getFontMetrics().stringWidth(empty);
                g.drawString(empty, left + Math.max(2, (plotWidth - emptyWidth) / 2),
                        top + plotHeight / 2);
                double slot = plotWidth / (double) labels.size();
                for (int i = 0; i < labels.size(); i++) {
                    String label = labels.get(i);
                    int labelWidth = g.getFontMetrics().stringWidth(label);
                    g.drawString(label, (float) (left + i * slot + (slot - labelWidth) / 2.0),
                            top + plotHeight + 16);
                }
                g.dispose();
                return;
            }
            double slot = plotWidth / (double) values.length;
            int barWidth = Math.max(5, Math.min(32, (int) (slot * 0.56)));
            g.setFont(Theme.font(9, Font.BOLD));
            for (int i = 0; i < values.length; i++) {
                if (values[i] == 0) {
                    continue;
                }
                int barHeight = (int) Math.round(values[i] * plotHeight / (double) scaleMaximum);
                double x = left + i * slot + (slot - barWidth) / 2.0;
                int y = top + plotHeight - barHeight;
                g.setColor(barColor);
                g.fill(new RoundRectangle2D.Double(x, y, barWidth, Math.max(2, barHeight), 6, 6));
                String valueLabel = Integer.toString(values[i]);
                int textWidth = g.getFontMetrics().stringWidth(valueLabel);
                g.setColor(Theme.TEXT);
                g.drawString(valueLabel, (float) (x + (barWidth - textWidth) / 2.0),
                        Math.max(top - 2, y - 4));

                g.setFont(Theme.font(9, Font.PLAIN));
                String label = labels.get(i);
                int labelWidth = g.getFontMetrics().stringWidth(label);
                g.setColor(MUTED);
                g.drawString(label, (float) (left + i * slot + (slot - labelWidth) / 2.0),
                        top + plotHeight + 16);
                g.setFont(Theme.font(9, Font.BOLD));
            }
            for (int i = 0; i < values.length; i++) {
                if (values[i] > 0) {
                    continue;
                }
                g.setFont(Theme.font(9, Font.PLAIN));
                String label = labels.get(i);
                int labelWidth = g.getFontMetrics().stringWidth(label);
                g.setColor(MUTED);
                g.drawString(label, (float) (left + i * slot + (slot - labelWidth) / 2.0),
                        top + plotHeight + 16);
            }
            g.dispose();
        }
    }

    private static final class DonutChart extends JPanel {
        private final int[] values;
        private final Color[] colors;
        private final String centerValue;
        private final String centerLabel;

        private DonutChart(int[] values, Color[] colors, String centerValue, String centerLabel) {
            this.values = values;
            this.colors = colors;
            this.centerValue = centerValue;
            this.centerLabel = centerLabel;
            setOpaque(false);
            setPreferredSize(new Dimension(100, 98));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int diameter = Math.max(38, Math.min(getWidth(), getHeight()) - 14);
            int x = (getWidth() - diameter) / 2;
            int y = (getHeight() - diameter) / 2;
            int total = 0;
            for (int value : values) {
                total += value;
            }
            g.setStroke(new BasicStroke(10, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            if (total == 0) {
                g.setColor(new Color(0xE8E1D4));
                g.drawOval(x + 5, y + 5, diameter - 10, diameter - 10);
            } else {
                double startAngle = 90;
                for (int i = 0; i < values.length; i++) {
                    if (values[i] <= 0) {
                        continue;
                    }
                    double extent = 360.0 * values[i] / total;
                    g.setColor(colors[i]);
                    g.draw(new Arc2D.Double(x + 5, y + 5, diameter - 10, diameter - 10,
                            startAngle, -extent, Arc2D.OPEN));
                    startAngle -= extent;
                }
            }
            g.setColor(Theme.TEXT);
            g.setFont(Theme.font(18, Font.BOLD));
            int valueWidth = g.getFontMetrics().stringWidth(centerValue);
            g.drawString(centerValue, (getWidth() - valueWidth) / 2, getHeight() / 2 + 1);
            g.setFont(Theme.font(8, Font.PLAIN));
            int labelWidth = g.getFontMetrics().stringWidth(centerLabel);
            g.setColor(MUTED);
            g.drawString(centerLabel, (getWidth() - labelWidth) / 2, getHeight() / 2 + 12);
            g.dispose();
        }
    }
}
