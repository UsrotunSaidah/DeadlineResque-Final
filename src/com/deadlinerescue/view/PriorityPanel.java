package com.deadlinerescue.view;

import com.deadlinerescue.controller.AppController;
import com.deadlinerescue.controller.PriorityController;
import com.deadlinerescue.controller.PriorityController.Level;
import com.deadlinerescue.controller.PriorityController.Ranked;
import com.deadlinerescue.model.Task;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;

/** Priority overview with actionable recommendations and task filters. */
public class PriorityPanel extends JPanel {
    private static final Color CRITICAL = new Color(0xD85C50);
    private static final Color HIGH = new Color(0xE08A3C);
    private static final Color MEDIUM = new Color(0x5E8FB6);
    private static final Color LOW = new Color(0x6B8F71);
    private static final Color BANNER = new Color(0x4F785B);
    private static final Color CRITICAL_BG = new Color(0xF2C9BC);
    private static final Color HIGH_BG = new Color(0xF6E2C8);
    private static final Color MEDIUM_BG = new Color(0xD6E4F2);
    private static final Color LOW_BG = new Color(0xDCE8D5);
    private static final float[] TABLE_WEIGHTS = {3.0f, 1.1f, 1.3f, 0.85f, 1.7f, 0.9f, 1.25f};
    private static final String ALL_CATEGORIES = "Semua kategori";
    private static final String[] STATUS_OPTIONS = {
        "Semua status", "Belum dimulai", "Sedang berjalan", "Ditahan", "Terlambat"
    };
    private static final String[] SORT_OPTIONS = {
        "Deadline terdekat", "Skor tertinggi", "Nama tugas A-Z"
    };
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM, HH:mm", new Locale("id", "ID"));
    private static final DateTimeFormatter UPCOMING_DATE_FORMAT =
            DateTimeFormatter.ofPattern("EEE, d MMM · HH:mm", new Locale("id", "ID"));
    private static final DateTimeFormatter URGENT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM", new Locale("id", "ID"));

    private final AppController appController;
    private final Consumer<Task> taskOpener;
    private final Consumer<Task> focusStarter;
    private final ScrollContent content = new ScrollContent();
    private Task.Priority priorityFilter;
    private Level scoreFilter;
    private String statusFilter = STATUS_OPTIONS[0];
    private String categoryFilter = ALL_CATEGORIES;
    private String sortMode = SORT_OPTIONS[0];

    public PriorityPanel(AppController appController) {
        this(appController, task -> { }, null);
    }

    public PriorityPanel(AppController appController, Consumer<Task> taskOpener) {
        this(appController, taskOpener, null);
    }

    public PriorityPanel(AppController appController, Consumer<Task> taskOpener,
                         Consumer<Task> focusStarter) {
        this.appController = appController;
        this.taskOpener = taskOpener;
        this.focusStarter = focusStarter;
        setLayout(new BorderLayout());
        setBackground(Theme.BG_APP);

        content.setLayout(new BorderLayout());
        content.setBackground(Theme.BG_APP);
        content.setBorder(new EmptyBorder(18, 24, 20, 24));
        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.BG_APP);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent event) {
                refresh();
            }
        });
        refresh();
    }

    /** Rebuilds the page from the current task and priority data. */
    public void refresh() {
        content.removeAll();
        LocalDateTime now = LocalDateTime.now();
        PriorityController priority = appController.getPriorityController();
        List<Ranked> ranking = priority.getRanking(now).stream()
                .filter(ranked -> priorityFilter == null
                        || ranked.task().getPriority() == priorityFilter)
                .toList();
        List<Ranked> visibleTasks = ranking.stream()
                .filter(ranked -> scoreFilter == null || ranked.level() == scoreFilter)
                .filter(ranked -> matchesStatus(ranked.task(), now))
                .filter(ranked -> matchesCategory(ranked.task()))
                .sorted(comparatorForSort())
                .toList();

        JPanel body = new JPanel(new StackLayout(12));
        body.setOpaque(false);
        body.add(createPageHeading());
        body.add(createSummaryCards(ranking));
        body.add(createRecommendation(ranking, now));
        body.add(createOverviewPanels(ranking, now));
        body.add(createUpcomingDeadlines(ranking, now));
        body.add(createTaskTable(ranking, visibleTasks, now));
        content.add(body, BorderLayout.CENTER);
        content.revalidate();
        content.repaint();
    }

    public void setPriorityFilter(Task.Priority priorityFilter) {
        this.priorityFilter = priorityFilter;
        refresh();
    }

    public void clearPriorityFilter() {
        if (priorityFilter != null || scoreFilter != null) {
            priorityFilter = null;
            scoreFilter = null;
            refresh();
        }
    }

    private JPanel createPageHeading() {
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 3));
        heading.setOpaque(false);
        JLabel title = new JLabel("Priority Center");
        title.setFont(Theme.font(22, Font.BOLD));
        title.setForeground(Theme.TEXT);
        JLabel subtitle = new JLabel("Tugas mana yang paling penting untuk dikerjakan sekarang?");
        subtitle.setFont(Theme.font(12, Font.PLAIN));
        subtitle.setForeground(Theme.TEXT_MUTED);
        heading.add(title);
        heading.add(subtitle);
        return heading;
    }

    private JPanel createSummaryCards(List<Ranked> ranking) {
        JPanel cards = new JPanel(new GridLayout(1, 4, 10, 0));
        cards.setOpaque(false);
        cards.add(summaryCard("Critical Tasks", countFor(ranking, Level.HIGH),
                "Kerjakan segera", CRITICAL_BG, CRITICAL));
        cards.add(summaryCard("High Tasks", countFor(ranking, Level.IMPORTANT),
                "Tenggat dekat", HIGH_BG, new Color(0x754421)));
        cards.add(summaryCard("Medium Tasks", countFor(ranking, Level.NEXT),
                "Jadwalkan minggu ini", MEDIUM_BG, new Color(0x294965)));
        cards.add(summaryCard("Low Tasks", countFor(ranking, Level.LATER),
                "Boleh menunggu", LOW_BG, new Color(0x2F4935)));
        return cards;
    }

    private int countFor(List<Ranked> ranking, Level level) {
        return (int) ranking.stream().filter(ranked -> ranked.level() == level).count();
    }

    private JPanel summaryCard(String title, int count, String detail, Color background, Color foreground) {
        RoundedPanel card = new RoundedPanel(background, 14, false);
        card.setLayout(new GridLayout(0, 1, 0, 1));
        card.setBorder(new EmptyBorder(12, 14, 11, 12));
        JLabel number = new JLabel(String.valueOf(count));
        number.setFont(Theme.font(25, Font.BOLD));
        number.setForeground(foreground);
        JLabel label = new JLabel(title);
        label.setFont(Theme.font(12, Font.BOLD));
        label.setForeground(foreground);
        JLabel description = new JLabel(detail);
        description.setFont(Theme.font(10, Font.PLAIN));
        description.setForeground(foreground.darker());
        card.add(number);
        card.add(label);
        card.add(description);
        return card;
    }

    private JPanel createRecommendation(List<Ranked> ranking, LocalDateTime now) {
        RoundedPanel banner = new RoundedPanel(BANNER, 16, false);
        banner.setLayout(new BorderLayout(16, 0));
        banner.setBorder(new EmptyBorder(12, 18, 12, 18));
        if (ranking.isEmpty()) {
            JPanel message = new JPanel(new GridLayout(0, 1, 0, 5));
            message.setOpaque(false);
            JLabel title = new JLabel("RESCUE RECOMMENDATION");
            title.setFont(Theme.font(10, Font.BOLD));
            title.setForeground(Theme.WHITE);
            JLabel empty = new JLabel("Belum ada tugas aktif untuk direkomendasikan.");
            empty.setFont(Theme.font(17, Font.BOLD));
            empty.setForeground(Theme.WHITE);
            message.add(title);
            message.add(empty);
            banner.add(message, BorderLayout.CENTER);
            return banner;
        }

        Ranked recommended = ranking.get(0);
        Task task = recommended.task();
        JPanel details = new JPanel(new StackLayout(3));
        details.setOpaque(false);
        JPanel eyebrow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        eyebrow.setOpaque(false);
        JLabel rescue = new JLabel("RESCUE RECOMMENDATION");
        rescue.setFont(Theme.font(10, Font.BOLD));
        rescue.setForeground(Theme.WHITE);
        eyebrow.add(rescue);
        eyebrow.add(Box.createHorizontalStrut(6));
        eyebrow.add(new PriorityPill("Recommended: " + levelTitle(recommended.level()),
                CRITICAL_BG, CRITICAL));

        JLabel title = new JLabel("Mulai kerjakan " + task.getTitle() + " sekarang!");
        title.setFont(Theme.font(16, Font.BOLD));
        title.setForeground(Theme.WHITE);
        JLabel reason = new JLabel(recommendationSummary(task, now));
        reason.setFont(Theme.font(10, Font.PLAIN));
        reason.setForeground(new Color(0xF0F5EF));
        JPanel factors = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        factors.setOpaque(false);
        factors.add(darkTag("Urgensi " + urgencyValue(task, now) + " · 40%"));
        factors.add(Box.createHorizontalStrut(5));
        factors.add(darkTag("Kepentingan " + task.getImportance() + " · 25%"));
        factors.add(Box.createHorizontalStrut(5));
        factors.add(darkTag("Sisa progres " + (100 - task.getProgressPercent()) + "% · 15%"));
        factors.add(Box.createHorizontalStrut(5));
        factors.add(darkTag("Kesulitan " + task.getDifficulty() + " · 10%"));
        factors.add(Box.createHorizontalStrut(5));
        factors.add(darkTag("Estimasi " + formatHours(task.getEstimatedHours()) + " · 10%"));
        details.add(eyebrow);
        details.add(title);
        details.add(reason);
        details.add(factors);
        banner.add(details, BorderLayout.CENTER);

        JPanel actions = new JPanel(new StackLayout(3));
        actions.setOpaque(false);
        JPanel score = new JPanel(new FlowLayout(FlowLayout.CENTER, 2, 0));
        score.setOpaque(false);
        JLabel scoreValue = new JLabel(String.format(Locale.ROOT, "%.1f",
                recommended.score() / 20.0));
        scoreValue.setFont(Theme.font(22, Font.BOLD));
        scoreValue.setForeground(Theme.WHITE);
        JLabel scoreScale = new JLabel("/5");
        scoreScale.setFont(Theme.font(10, Font.BOLD));
        scoreScale.setForeground(Theme.WHITE);
        score.add(scoreValue);
        score.add(scoreScale);
        JLabel scoreLabel = new JLabel("Priority score", SwingConstants.CENTER);
        scoreLabel.setFont(Theme.font(9, Font.PLAIN));
        scoreLabel.setForeground(new Color(0xE4EEE5));
        actions.add(score);
        actions.add(scoreLabel);
        if (focusStarter != null) {
            ActionButton start = new ActionButton("Start Focus", Theme.WHITE, BANNER, false);
            start.setFont(Theme.font(10, Font.BOLD));
            start.setIcon(IconFactory.icon(IconFactory.Type.FOCUS, BANNER));
            start.setIconTextGap(4);
            start.setPreferredSize(new Dimension(142, 32));
            start.addActionListener(event -> focusStarter.accept(task));
            actions.add(start);
        }
        JButton detailsButton = new JButton("Lihat detail rekomendasi");
        detailsButton.setFont(Theme.font(9, Font.BOLD));
        detailsButton.setForeground(Theme.WHITE);
        detailsButton.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0xAFC3B1), 1, true), new EmptyBorder(5, 6, 5, 6)));
        detailsButton.setContentAreaFilled(false);
        detailsButton.setFocusPainted(false);
        detailsButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        detailsButton.setPreferredSize(new Dimension(142, 30));
        detailsButton.addActionListener(event -> taskOpener.accept(task));
        actions.add(detailsButton);
        banner.add(actions, BorderLayout.EAST);
        return banner;
    }

    private JPanel createOverviewPanels(List<Ranked> ranking, LocalDateTime now) {
        JPanel panels = new JPanel(new GridLayout(1, 2, 12, 0));
        panels.setOpaque(false);
        panels.add(createUrgentTasks(ranking, now));
        panels.add(createEisenhowerMatrix(ranking, now));
        return panels;
    }

    private JPanel createUrgentTasks(List<Ranked> ranking, LocalDateTime now) {
        RoundedPanel card = sectionCard();
        card.setLayout(new StackLayout(8));
        List<Ranked> urgent = ranking.stream()
                .filter(ranked -> isUrgent(ranked.task(), now))
                .limit(3)
                .toList();
        card.add(sectionHeading("Urgent Tasks", urgent.size() + " tugas mendesak"));
        if (urgent.isEmpty()) {
            card.add(emptyMessage("Tidak ada tugas dengan deadline dalam 48 jam."));
        } else {
            for (Ranked ranked : urgent) {
                card.add(createUrgentTask(ranked, now));
            }
        }
        card.add(filler(), StackLayout.FILL);
        return card;
    }

    private JPanel createUrgentTask(Ranked ranked, LocalDateTime now) {
        Task task = ranked.task();
        RoundedPanel item = new RoundedPanel(Theme.WHITE, 13, false);
        item.setLayout(new StackLayout(5));
        item.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 4, 0, 0, colorFor(ranked.level())),
                new EmptyBorder(9, 10, 9, 10)));

        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        JLabel title = new JLabel(task.getTitle());
        title.setFont(Theme.font(12, Font.BOLD));
        title.setForeground(Theme.TEXT);
        title.setToolTipText(task.getTitle());
        header.add(title, BorderLayout.CENTER);
        header.add(new PriorityPill(levelTitle(ranked.level()),
                backgroundFor(ranked.level()), colorFor(ranked.level())), BorderLayout.EAST);
        JLabel due = new JLabel("<html>" + urgentDeadlineText(task, now) + "</html>");
        due.setFont(Theme.font(10, Font.PLAIN));
        due.setForeground(isOverdue(task, now) ? CRITICAL : Theme.TEXT_MUTED);
        JLabel progressLabel = new JLabel("Progress");
        progressLabel.setFont(Theme.font(10, Font.PLAIN));
        progressLabel.setForeground(Theme.TEXT_MUTED);
        item.add(header);
        item.add(due);
        item.add(progressLabel);
        item.add(progressLine(task, colorFor(ranked.level())));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        actions.setOpaque(false);
        if (focusStarter != null) {
            ActionButton start = new ActionButton("Start Focus", Theme.SAGE, Theme.WHITE, false);
            start.setFont(Theme.font(10, Font.BOLD));
            start.setIcon(IconFactory.icon(IconFactory.Type.FOCUS, Theme.WHITE));
            start.setIconTextGap(4);
            start.setPreferredSize(new Dimension(112, 34));
            start.addActionListener(event -> focusStarter.accept(task));
            actions.add(start);
        }
        ActionButton view = new ActionButton("View Task", Theme.CARD, Theme.TEXT, true);
        view.setFont(Theme.font(10, Font.BOLD));
        view.setPreferredSize(new Dimension(86, 34));
        view.addActionListener(event -> taskOpener.accept(task));
        actions.add(view);
        item.add(actions);
        return item;
    }

    private String urgentDeadlineText(Task task, LocalDateTime now) {
        String date;
        if (task.getDueDate() == null) {
            date = "Tanpa deadline";
        } else if (task.getDueDate().toLocalDate().equals(now.toLocalDate().plusDays(1))) {
            date = "Besok, " + URGENT_DATE_FORMAT.format(task.getDueDate());
        } else if (task.getDueDate().toLocalDate().equals(now.toLocalDate())) {
            date = "Hari ini, " + URGENT_DATE_FORMAT.format(task.getDueDate());
        } else {
            date = URGENT_DATE_FORMAT.format(task.getDueDate());
        }
        String relative = task.getDueDate() == null ? ""
                : " · <b>" + escapeHtml(remainingTime(task.getDueDate(), now)) + "</b>";
        return "Deadline: " + escapeHtml(date) + relative;
    }

    private JPanel createEisenhowerMatrix(List<Ranked> ranking, LocalDateTime now) {
        RoundedPanel card = sectionCard();
        card.setLayout(new BorderLayout(0, 6));
        card.add(matrixHeading(), BorderLayout.NORTH);
        JPanel matrix = new JPanel(new GridBagLayout());
        matrix.setOpaque(false);
        addMatrixCell(matrix, axisLabel("Mendesak", SwingConstants.CENTER), 1, 0, 1, 0);
        addMatrixCell(matrix, axisLabel("Tidak mendesak", SwingConstants.CENTER), 2, 0, 1, 0);
        addMatrixCell(matrix, axisLabel("Penting", SwingConstants.RIGHT), 0, 1, 0, 1);
        addMatrixCell(matrix, axisLabel("<html>Kurang<br>penting</html>", SwingConstants.RIGHT), 0, 2, 0, 1);
        addMatrixCell(matrix, matrixCell("DO FIRST", "Penting dan mendesak",
                CRITICAL_BG, quadrant(ranking, now, true, true)), 1, 1, 1, 1);
        addMatrixCell(matrix, matrixCell("SCHEDULE", "Penting, belum mendesak",
                MEDIUM_BG, quadrant(ranking, now, true, false)), 2, 1, 1, 1);
        addMatrixCell(matrix, matrixCell("DELEGATE", "Mendesak, kurang penting",
                HIGH_BG, quadrant(ranking, now, false, true)), 1, 2, 1, 1);
        addMatrixCell(matrix, matrixCell("ELIMINATE", "Tidak penting dan tidak mendesak",
                new Color(0xE9E3D6), quadrant(ranking, now, false, false)), 2, 2, 1, 1);
        card.add(matrix, BorderLayout.CENTER);
        return card;
    }

    private JPanel matrixHeading() {
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 3));
        heading.setOpaque(false);
        JLabel title = new JLabel("Task Priority Matrix");
        title.setFont(Theme.font(15, Font.BOLD));
        title.setForeground(Theme.TEXT);
        heading.add(title);
        return heading;
    }

    private JLabel axisLabel(String text, int alignment) {
        JLabel label = new JLabel(text, alignment);
        label.setFont(Theme.font(10, Font.BOLD));
        label.setForeground(Theme.TEXT_MUTED);
        return label;
    }

    private void addMatrixCell(JPanel matrix, Component component, int x, int y,
                               double weightX, double weightY) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = x;
        constraints.gridy = y;
        constraints.weightx = weightX;
        constraints.weighty = weightY;
        constraints.fill = GridBagConstraints.BOTH;
        constraints.anchor = GridBagConstraints.CENTER;
        constraints.insets = new Insets(5, 6, 5, 6);
        matrix.add(component, constraints);
    }

    private List<Ranked> quadrant(List<Ranked> ranking, LocalDateTime now,
                                  boolean important, boolean urgent) {
        return ranking.stream()
                .filter(ranked -> (ranked.task().getImportance() >= 4) == important)
                .filter(ranked -> isUrgent(ranked.task(), now) == urgent)
                .limit(2)
                .toList();
    }

    private JPanel matrixCell(String title, String subtitle, Color color, List<Ranked> tasks) {
        RoundedPanel cell = new RoundedPanel(color, 16, false);
        cell.setLayout(new StackLayout(6));
        cell.setBorder(new EmptyBorder(13, 14, 12, 14));
        JLabel heading = new JLabel(title);
        heading.setFont(Theme.font(11, Font.BOLD));
        heading.setForeground(Theme.TEXT);
        JLabel description = new JLabel(subtitle);
        description.setFont(Theme.font(10, Font.BOLD));
        description.setForeground(color.darker());
        cell.add(heading);
        cell.add(description);
        if (tasks.isEmpty()) {
            cell.add(matrixTaskLabel("Belum ada tugas", false, null, color.darker()));
        } else {
            for (Ranked task : tasks) {
                cell.add(matrixTaskLabel(task.task().getTitle(), true, task.task(), color.darker()));
            }
        }
        return cell;
    }

    private JLabel matrixTaskLabel(String text, boolean clickable, Task task, Color tint) {
        JLabel label = new MatrixTaskPill(text, tint, clickable);
        if (clickable) {
            label.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            label.setToolTipText(text);
            label.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent event) {
                    taskOpener.accept(task);
                }
            });
        }
        return label;
    }

    private JPanel createUpcomingDeadlines(List<Ranked> ranking, LocalDateTime now) {
        RoundedPanel section = sectionCard();
        section.setLayout(new BorderLayout(0, 9));
        List<Ranked> upcoming = ranking.stream()
                .filter(ranked -> ranked.task().getDueDate() != null)
                .filter(ranked -> !ranked.task().getDueDate().isBefore(now))
                .sorted(Comparator.comparing(ranked -> ranked.task().getDueDate()))
                .limit(4)
                .toList();
        section.add(sectionHeading("Upcoming Deadlines", upcoming.size() + " tenggat terdekat"),
                BorderLayout.NORTH);
        if (upcoming.isEmpty()) {
            section.add(emptyMessage("Belum ada deadline mendatang."), BorderLayout.CENTER);
            return section;
        }
        JPanel cards = new JPanel(new GridLayout(1, upcoming.size(), 8, 0));
        cards.setOpaque(false);
        for (Ranked ranked : upcoming) {
            cards.add(deadlineCard(ranked, now));
        }
        section.add(cards, BorderLayout.CENTER);
        return section;
    }

    private JPanel deadlineCard(Ranked ranked, LocalDateTime now) {
        Task task = ranked.task();
        RoundedPanel card = new RoundedPanel(Theme.WHITE, 11, false);
        card.setLayout(new StackLayout(4));
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(Theme.TAN, 1, true), new EmptyBorder(7, 8, 7, 8)));
        JPanel top = new JPanel(new BorderLayout(4, 0));
        top.setOpaque(false);
        JLabel due = new JLabel(UPCOMING_DATE_FORMAT.format(task.getDueDate()));
        due.setFont(Theme.font(8, Font.PLAIN));
        due.setForeground(Theme.TEXT_MUTED);
        due.setToolTipText(UPCOMING_DATE_FORMAT.format(task.getDueDate()));
        top.add(due, BorderLayout.CENTER);
        top.add(new PriorityPill(levelTitle(ranked.level()),
                backgroundFor(ranked.level()), colorFor(ranked.level())), BorderLayout.EAST);
        JLabel title = new JLabel(task.getTitle());
        title.setFont(Theme.font(9, Font.BOLD));
        title.setForeground(Theme.TEXT);
        title.setToolTipText(task.getTitle());
        JLabel remaining = new JLabel(remainingTime(task.getDueDate(), now));
        remaining.setFont(Theme.font(8, Font.PLAIN));
        remaining.setForeground(isOverdue(task, now) ? CRITICAL : Theme.TEXT_MUTED);
        card.add(top);
        card.add(title);
        card.add(remaining);
        card.add(progressLine(task, colorFor(ranked.level())));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                taskOpener.accept(task);
            }
        });
        return card;
    }

    private String remainingTime(LocalDateTime dueDate, LocalDateTime now) {
        Duration remaining = Duration.between(now, dueDate);
        if (remaining.isNegative() || remaining.isZero()) {
            return "Tenggat terlewat";
        }
        long days = remaining.toDays();
        long hours = remaining.toHoursPart();
        if (days > 0) {
            return hours > 0 ? "Sisa " + days + " hari " + hours + " jam" : "Sisa " + days + " hari";
        }
        long minutes = remaining.toMinutes();
        if (minutes < 60) {
            return "Sisa " + Math.max(1, minutes) + " menit";
        }
        return "Sisa " + remaining.toHours() + " jam";
    }

    private JPanel createTaskTable(List<Ranked> ranking, List<Ranked> visibleTasks, LocalDateTime now) {
        RoundedPanel section = sectionCard();
        section.setLayout(new StackLayout(5));
        JPanel heading = new JPanel(new BorderLayout(8, 0));
        heading.setOpaque(false);
        heading.add(sectionHeading("All Priority Tasks", "Menampilkan " + visibleTasks.size()
                + " dari " + ranking.size() + " tugas"), BorderLayout.CENTER);
        if (priorityFilter != null) {
            JPanel filterActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
            filterActions.setOpaque(false);
            filterActions.add(tag("Filter: " + taskPriorityTitle(priorityFilter), LOW_BG, LOW));
            ActionButton clear = new ActionButton("Hapus filter", Theme.CARD, Theme.TEXT, true);
            clear.setFont(Theme.font(9, Font.BOLD));
            clear.addActionListener(event -> clearPriorityFilter());
            filterActions.add(clear);
            heading.add(filterActions, BorderLayout.EAST);
        }
        section.add(heading);
        section.add(createLevelFilters());
        section.add(createTableControls(ranking));

        if (visibleTasks.isEmpty()) {
            section.add(emptyMessage("Tidak ada tugas yang cocok dengan filter ini."));
        } else {
            section.add(createTableHeader());
            for (Ranked ranked : visibleTasks) {
                section.add(createTaskRow(ranked, now));
            }
        }
        return section;
    }

    private JPanel createLevelFilters() {
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        filters.setOpaque(false);
        filters.add(filterButton("Semua", null));
        filters.add(filterButton("Critical", Level.HIGH));
        filters.add(filterButton("High", Level.IMPORTANT));
        filters.add(filterButton("Medium", Level.NEXT));
        filters.add(filterButton("Low", Level.LATER));
        return filters;
    }

    private ActionButton filterButton(String title, Level level) {
        boolean selected = scoreFilter == level;
        ActionButton button = new ActionButton(title, selected ? Theme.SAGE : Theme.WHITE,
                selected ? Theme.WHITE : Theme.TEXT, false);
        button.setFont(Theme.font(10, Font.BOLD));
        button.setPreferredSize(new Dimension(title.length() > 7 ? 72 : 54, 27));
        if (!selected) {
            button.setBorderPainted(true);
            button.setBorder(BorderFactory.createCompoundBorder(
                    new LineBorder(Theme.TAN, 1, true), new EmptyBorder(0, 0, 0, 0)));
        }
        button.addActionListener(event -> {
            scoreFilter = level;
            refresh();
        });
        return button;
    }

    private JPanel createTableControls(List<Ranked> ranking) {
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        controls.setOpaque(false);
        Set<String> categories = new LinkedHashSet<>();
        categories.add(ALL_CATEGORIES);
        ranking.stream().map(ranked -> categoryName(ranked.task()))
                .sorted(String.CASE_INSENSITIVE_ORDER).forEach(categories::add);
        if (!categories.contains(categoryFilter)) {
            categoryFilter = ALL_CATEGORIES;
        }
        controls.add(comboGroup("Urutkan", SORT_OPTIONS, sortMode,
                value -> sortMode = value, 132));
        controls.add(comboGroup("Status", STATUS_OPTIONS, statusFilter,
                value -> statusFilter = value, 116));
        controls.add(comboGroup("Kategori", categories.toArray(new String[0]), categoryFilter,
                value -> categoryFilter = value, 132));
        return controls;
    }

    private JPanel comboGroup(String label, String[] options, String selected,
                              Consumer<String> change, int width) {
        JPanel group = new JPanel(new StackLayout(3));
        group.setOpaque(false);
        JLabel caption = muted(label);
        caption.setFont(Theme.font(9, Font.PLAIN));
        group.add(caption);
        group.add(createCombo(options, selected, change, width));
        return group;
    }

    private JComboBox<String> createCombo(String[] options, String selected, Consumer<String> change, int width) {
        JComboBox<String> combo = new JComboBox<>(options);
        combo.setSelectedItem(selected);
        combo.setFont(Theme.font(10, Font.PLAIN));
        combo.setForeground(Theme.TEXT);
        combo.setBackground(Theme.WHITE);
        combo.setBorder(new LineBorder(Theme.TAN, 1, true));
        combo.setPreferredSize(new Dimension(width, 27));
        combo.addActionListener(event -> {
            String value = (String) combo.getSelectedItem();
            if (value != null && !value.equals(selected)) {
                change.accept(value);
                refresh();
            }
        });
        return combo;
    }

    private JPanel createTableHeader() {
        JPanel header = tableGridRow();
        addTableCell(header, muted("TUGAS"), 0);
        addTableCell(header, muted("KATEGORI"), 1);
        addTableCell(header, muted("DEADLINE"), 2);
        addTableCell(header, muted("KESULITAN"), 3);
        addTableCell(header, muted("PROGRESS"), 4);
        addTableCell(header, muted("PRIORITAS"), 5);
        addTableCell(header, muted("AKSI"), 6);
        return header;
    }

    private JPanel createTaskRow(Ranked ranked, LocalDateTime now) {
        Task task = ranked.task();
        JPanel row = new JPanel(new WeightedColumnsLayout());
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, new Color(0xE8E0D1)),
                new EmptyBorder(6, 0, 6, 0)));

        JPanel taskCell = new JPanel(new BorderLayout());
        taskCell.setOpaque(false);
        JLabel title = tableLabel(task.getTitle(), 160, Font.BOLD);
        title.setFont(Theme.font(11, Font.BOLD));
        title.setForeground(Theme.TEXT);
        title.setToolTipText(task.getTitle());
        taskCell.add(title, BorderLayout.CENTER);
        taskCell.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        taskCell.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                taskOpener.accept(task);
            }
        });

        JLabel category = tableLabel(categoryName(task), 90, Font.PLAIN);
        category.setToolTipText(categoryName(task));
        JPanel deadline = new JPanel(new GridLayout(0, 1, 0, 2));
        deadline.setOpaque(false);
        deadline.add(tableLabel(task.getDueDate() == null ? "Tanpa deadline"
                : DATE_FORMAT.format(task.getDueDate()), 100, Font.PLAIN));
        deadline.setToolTipText(task.getDueDate() == null ? "Tanpa deadline" : dueText(task, now));
        JLabel difficulty = bodyLabel(difficultyLabel(task), Font.PLAIN);
        JPanel progress = progressLine(task, colorFor(ranked.level()));
        JLabel priority = tag(levelTitle(ranked.level()), backgroundFor(ranked.level()),
                colorFor(ranked.level()));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 3, 0));
        actions.setOpaque(false);
        actions.add(new TableActionButton(TableActionButton.EDIT, "Edit tugas", () -> {
            TaskEditDialog.show(this, appController, task);
            refresh();
        }));
        actions.add(new TableActionButton(TableActionButton.DETAILS,
                "Lihat detail tugas", () -> taskOpener.accept(task)));
        actions.add(new TableActionButton(TableActionButton.COMPLETE, "Tandai selesai", () -> {
            appController.getTaskController().markCompleted(task.getId(), true);
            refresh();
        }));

        addTableCell(row, taskCell, 0);
        addTableCell(row, category, 1);
        addTableCell(row, deadline, 2);
        addTableCell(row, difficulty, 3);
        addTableCell(row, progress, 4);
        addTableCell(row, priority, 5);
        addTableCell(row, actions, 6);
        return row;
    }

    private JPanel tableGridRow() {
        JPanel row = new JPanel(new WeightedColumnsLayout());
        row.setOpaque(false);
        return row;
    }

    private void addTableCell(JPanel row, Component component, int column) {
        JPanel cell = new JPanel(new BorderLayout());
        cell.setOpaque(false);
        cell.add(component, BorderLayout.CENTER);
        cell.setBorder(new EmptyBorder(0, 5, 0, 5));
        row.add(cell, Integer.valueOf(column));
    }

    private JLabel tableLabel(String text, int width, int style) {
        JLabel label = new JLabel("<html><div style='width:" + width + "px'>"
                + escapeHtml(text) + "</div></html>");
        label.setFont(Theme.font(10, style));
        label.setForeground(Theme.TEXT);
        label.setVerticalAlignment(SwingConstants.CENTER);
        return label;
    }

    private JPanel progressLine(Task task, Color color) {
        JPanel line = new JPanel(new BorderLayout(5, 0));
        line.setOpaque(false);
        ProgressTrack track = new ProgressTrack(task.getProgressPercent(), color);
        line.add(track, BorderLayout.CENTER);
        JLabel value = new JLabel(task.getProgressPercent() + "%");
        value.setFont(Theme.font(9, Font.BOLD));
        value.setForeground(Theme.TEXT);
        value.setHorizontalAlignment(SwingConstants.RIGHT);
        line.add(value, BorderLayout.EAST);
        line.setPreferredSize(new Dimension(100, 14));
        return line;
    }

    private RoundedPanel sectionCard() {
        RoundedPanel section = new RoundedPanel(Theme.CARD, 14, false);
        section.setBorder(new EmptyBorder(13, 13, 13, 13));
        return section;
    }

    private JPanel sectionHeading(String title, String subtitle) {
        JPanel heading = new JPanel(new BorderLayout(8, 0));
        heading.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(Theme.font(14, Font.BOLD));
        label.setForeground(Theme.TEXT);
        JLabel hint = new JLabel(subtitle);
        hint.setFont(Theme.font(9, Font.PLAIN));
        hint.setForeground(Theme.TEXT_MUTED);
        heading.add(label, BorderLayout.CENTER);
        heading.add(hint, BorderLayout.EAST);
        return heading;
    }

    private JLabel emptyMessage(String text) {
        JLabel message = new JLabel(text);
        message.setFont(Theme.font(11, Font.PLAIN));
        message.setForeground(Theme.TEXT_MUTED);
        return message;
    }

    private JPanel filler() {
        JPanel filler = new JPanel();
        filler.setOpaque(false);
        return filler;
    }

    private JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(9, Font.BOLD));
        label.setForeground(Theme.TEXT_MUTED);
        return label;
    }

    private JLabel bodyLabel(String text, int style) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(10, style));
        label.setForeground(Theme.TEXT);
        return label;
    }

    private JLabel tag(String text, Color background, Color foreground) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(9, Font.BOLD));
        label.setForeground(foreground);
        label.setOpaque(true);
        label.setBackground(background);
        label.setBorder(new EmptyBorder(3, 7, 3, 7));
        return label;
    }

    private JLabel darkTag(String text) {
        return new PriorityPill(text, new Color(0x698A70), Theme.WHITE);
    }

    private boolean matchesStatus(Task task, LocalDateTime now) {
        switch (statusFilter) {
            case "Belum dimulai":
                return task.getStatus() == Task.Status.NOT_STARTED;
            case "Sedang berjalan":
                return task.getStatus() == Task.Status.IN_PROGRESS;
            case "Ditahan":
                return task.getStatus() == Task.Status.ON_HOLD;
            case "Terlambat":
                return isOverdue(task, now);
            default:
                return true;
        }
    }

    private boolean matchesCategory(Task task) {
        return ALL_CATEGORIES.equals(categoryFilter) || categoryName(task).equals(categoryFilter);
    }

    private Comparator<Ranked> comparatorForSort() {
        switch (sortMode) {
            case "Skor tertinggi":
                return Comparator.comparingInt(Ranked::score).reversed();
            case "Nama tugas A-Z":
                return Comparator.comparing(ranked -> ranked.task().getTitle(),
                        String.CASE_INSENSITIVE_ORDER);
            default:
                return Comparator.comparing(ranked -> ranked.task().getDueDate(),
                        Comparator.nullsLast(Comparator.naturalOrder()));
        }
    }

    private String categoryName(Task task) {
        String project = task.getProject();
        if (project == null || project.isBlank()) {
            return "Tanpa kategori";
        }
        int separator = project.lastIndexOf('|');
        return (separator >= 0 ? project.substring(separator + 1) : project).trim();
    }

    private String difficultyLabel(Task task) {
        if (task.getDifficulty() <= 2) {
            return "Mudah";
        }
        return task.getDifficulty() >= 4 ? "Sulit" : "Sedang";
    }

    private String recommendationSummary(Task task, LocalDateTime now) {
        return deadlineSummary(task, now) + ", progres baru " + task.getProgressPercent()
                + "%, dan estimasi pengerjaan masih " + formatHours(task.getEstimatedHours()) + ".";
    }

    private String deadlineSummary(Task task, LocalDateTime now) {
        if (task.getDueDate() == null) {
            return "Belum ada deadline";
        }
        Duration remaining = Duration.between(now, task.getDueDate());
        if (remaining.isNegative() || remaining.isZero()) {
            return "Deadline sudah terlewat";
        }
        long days = remaining.toDays();
        if (days > 0) {
            return "Deadline tinggal " + days + " hari";
        }
        long hours = Math.max(1, remaining.toHours());
        return "Deadline tinggal " + hours + " jam";
    }

    private String formatHours(double hours) {
        return hours == Math.rint(hours) ? (int) hours + " jam" : hours + " jam";
    }

    private String dueText(Task task, LocalDateTime now) {
        if (task.getDueDate() == null) {
            return "tanpa deadline";
        }
        return PriorityController.dueLabel(task, now);
    }

    private boolean isUrgent(Task task, LocalDateTime now) {
        return task.getDueDate() != null && PriorityController.hoursLeft(task, now) <= 48;
    }

    private boolean isOverdue(Task task, LocalDateTime now) {
        return task.getDueDate() != null && task.getDueDate().isBefore(now);
    }

    private int urgencyValue(Task task, LocalDateTime now) {
        if (task.getDueDate() == null) {
            return 1;
        }
        double hours = PriorityController.hoursLeft(task, now);
        if (hours <= 0) {
            return 5;
        }
        if (hours <= 24) {
            return 5;
        }
        if (hours <= 48) {
            return 4;
        }
        if (hours <= 72) {
            return 3;
        }
        return hours <= 168 ? 2 : 1;
    }

    static Color colorFor(Level level) {
        switch (level) {
            case HIGH:
                return CRITICAL;
            case IMPORTANT:
                return HIGH;
            case NEXT:
                return MEDIUM;
            default:
                return LOW;
        }
    }

    private Color backgroundFor(Level level) {
        switch (level) {
            case HIGH:
                return CRITICAL_BG;
            case IMPORTANT:
                return HIGH_BG;
            case NEXT:
                return MEDIUM_BG;
            default:
                return LOW_BG;
        }
    }

    private String levelTitle(Level level) {
        switch (level) {
            case HIGH:
                return "Critical";
            case IMPORTANT:
                return "High";
            case NEXT:
                return "Medium";
            default:
                return "Low";
        }
    }

    private String taskPriorityTitle(Task.Priority priority) {
        switch (priority) {
            case HIGH:
                return "High";
            case MEDIUM:
                return "Medium";
            default:
                return "Low";
        }
    }

    private String escapeHtml(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static final class ProgressTrack extends JPanel {
        private final int progress;
        private final Color fill;

        ProgressTrack(int progress, Color fill) {
            this.progress = Math.max(0, Math.min(100, progress));
            this.fill = fill;
            setOpaque(false);
            setPreferredSize(new Dimension(60, 8));
            setMinimumSize(new Dimension(24, 8));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int height = Math.min(6, getHeight());
            int y = (getHeight() - height) / 2;
            g.setColor(Theme.TAN);
            g.fillRoundRect(0, y, getWidth(), height, height, height);
            g.setColor(fill);
            g.fillRoundRect(0, y, getWidth() * progress / 100, height, height, height);
            g.dispose();
        }
    }

    private static final class TableActionButton extends JButton {
        private static final int EDIT = 0;
        private static final int DETAILS = 1;
        private static final int COMPLETE = 2;
        private final int type;

        TableActionButton(int type, String tooltip, Runnable action) {
            this.type = type;
            setToolTipText(tooltip);
            setPreferredSize(new Dimension(28, 28));
            setMinimumSize(new Dimension(28, 28));
            setBorder(new LineBorder(Theme.TAN, 1, true));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(event -> action.run());
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(getModel().isRollover() ? new Color(0xEDE6D3) : Theme.CARD);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            g.setColor(Theme.SAGE);
            g.setStroke(new java.awt.BasicStroke(1.3f,
                    java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
            int x = (getWidth() - 14) / 2;
            int y = (getHeight() - 14) / 2;
            if (type == EDIT) {
                g.drawLine(x + 3, y + 11, x + 10, y + 4);
                g.drawLine(x + 2, y + 12, x + 5, y + 11);
                g.drawLine(x + 10, y + 4, x + 12, y + 6);
                g.drawLine(x + 5, y + 11, x + 3, y + 9);
            } else if (type == COMPLETE) {
                g.drawOval(x + 1, y + 1, 12, 12);
                g.drawLine(x + 4, y + 7, x + 6, y + 9);
                g.drawLine(x + 6, y + 9, x + 10, y + 4);
            } else {
                g.drawRoundRect(x + 2, y + 1, 10, 12, 1, 1);
                g.drawLine(x + 4, y + 5, x + 10, y + 5);
                g.drawLine(x + 4, y + 8, x + 10, y + 8);
                g.drawLine(x + 4, y + 11, x + 8, y + 11);
            }
            g.dispose();
        }
    }

    private static final class PriorityPill extends JLabel {
        private final Color background;

        PriorityPill(String text, Color background, Color foreground) {
            super(text);
            this.background = background;
            setFont(Theme.font(8, Font.BOLD));
            setForeground(foreground);
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(new EmptyBorder(2, 7, 2, 7));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(background);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class MatrixTaskPill extends JLabel {
        private MatrixTaskPill(String text, Color tint, boolean clickable) {
            super("<html><div style='width:130px'>" + escapeHtml(text) + "</div></html>");
            setFont(Theme.font(10, clickable ? Font.BOLD : Font.PLAIN));
            setForeground(clickable ? tint.darker() : Theme.TEXT_MUTED);
            setBorder(new EmptyBorder(6, 9, 6, 9));
            setOpaque(false);
            setToolTipText(clickable ? text : null);
        }

        private static String escapeHtml(String text) {
            return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(0xF9F7F1));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    private static final class WeightedColumnsLayout implements LayoutManager2 {
        private final Map<Component, Integer> columns = new IdentityHashMap<>();

        @Override
        public void addLayoutComponent(Component component, Object constraints) {
            if (!(constraints instanceof Integer) || (Integer) constraints < 0
                    || (Integer) constraints >= TABLE_WEIGHTS.length) {
                throw new IllegalArgumentException("A valid table column index is required.");
            }
            columns.put(component, (Integer) constraints);
        }

        @Override
        public void addLayoutComponent(String name, Component component) {
            throw new IllegalArgumentException("A table column index is required.");
        }

        @Override
        public void removeLayoutComponent(Component component) {
            columns.remove(component);
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            return size(parent, false);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return size(parent, true);
        }

        private Dimension size(Container parent, boolean minimum) {
            double widestRatio = 0;
            int height = 0;
            double totalWeight = 0;
            for (float weight : TABLE_WEIGHTS) {
                totalWeight += weight;
            }
            for (Component child : parent.getComponents()) {
                Dimension childSize = minimum ? child.getMinimumSize() : child.getPreferredSize();
                Integer column = columns.get(child);
                if (column != null) {
                    widestRatio = Math.max(widestRatio, childSize.width / TABLE_WEIGHTS[column]);
                }
                height = Math.max(height, childSize.height);
            }
            Insets insets = parent.getInsets();
            return new Dimension((int) Math.ceil(widestRatio * totalWeight) + insets.left + insets.right,
                    height + insets.top + insets.bottom);
        }

        @Override
        public Dimension maximumLayoutSize(Container target) {
            return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
        }

        @Override
        public void layoutContainer(Container parent) {
            Insets insets = parent.getInsets();
            int width = parent.getWidth() - insets.left - insets.right;
            int height = parent.getHeight() - insets.top - insets.bottom;
            double totalWeight = 0;
            for (float weight : TABLE_WEIGHTS) {
                totalWeight += weight;
            }
            int x = insets.left;
            double consumedWeight = 0;
            for (Component child : parent.getComponents()) {
                Integer column = columns.get(child);
                if (column == null) {
                    continue;
                }
                consumedWeight += TABLE_WEIGHTS[column];
                int nextX = insets.left + (int) Math.round(width * consumedWeight / totalWeight);
                child.setBounds(x, insets.top, nextX - x, height);
                x = nextX;
            }
        }

        @Override
        public float getLayoutAlignmentX(Container target) {
            return 0;
        }

        @Override
        public float getLayoutAlignmentY(Container target) {
            return 0.5f;
        }

        @Override
        public void invalidateLayout(Container target) {
        }
    }
}
