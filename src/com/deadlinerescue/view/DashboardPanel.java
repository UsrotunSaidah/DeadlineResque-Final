package com.deadlinerescue.view;

import com.deadlinerescue.controller.AppController;
import com.deadlinerescue.model.Task;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

public class DashboardPanel extends JPanel {
    private static final Color PAGE = new Color(0xF5EFE3);
    private static final Color CARD = new Color(0xFFFCF6);
    private static final Color BORDER = new Color(0xEAE1D1);
    private static final Color TEXT = new Color(0x26352D);
    private static final Color MUTED = new Color(0x69766E);
    private static final Color GREEN = new Color(0x729878);
    private static final Color GREEN_LIGHT = new Color(0xA9C4B5);
    private static final Color GREEN_TINT = new Color(0xDDE9D7);
    private static final Color BLUE = new Color(0x4C7A9C);
    private static final Color BLUE_TINT = new Color(0xD7E5F0);
    private static final Color ORANGE = new Color(0xA96823);
    private static final Color ORANGE_TINT = new Color(0xF8E3C9);
    private static final Color RED = new Color(0xA83D2D);
    private static final Color RED_TINT = new Color(0xF5D2C9);
    private static final DateTimeFormatter DEADLINE_FORMAT =
            DateTimeFormatter.ofPattern("EEE, d MMM · h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_INPUT = DateTimeFormatter.ISO_LOCAL_DATE;

    private final AppController appController;
    private final Consumer<TaskListPanel.Filter> taskFilterListener;
    private final JPanel surface = new JPanel(new BorderLayout());
    private String username = "Valie";

    public DashboardPanel(AppController appController, Consumer<TaskListPanel.Filter> taskFilterListener) {
        this.appController = appController;
        this.taskFilterListener = taskFilterListener;
        setLayout(new BorderLayout());
        setBackground(PAGE);
        surface.setBackground(PAGE);
        add(surface, BorderLayout.CENTER);
        refreshDashboard();
    }

    public void refreshDashboard() {
        surface.removeAll();
        DashboardContent content = new DashboardContent();
        content.setLayout(new GridBagLayout());
        content.setBackground(PAGE);
        content.setBorder(new EmptyBorder(18, 19, 18, 19));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.gridy = 0;
        c.insets = new Insets(0, 0, 12, 0);
        content.add(createHeader(), c);
        c.gridy++;
        c.insets = new Insets(0, 0, 13, 0);
        content.add(createSummaryCards(), c);
        c.gridy++;
        c.insets = new Insets(0, 0, 13, 0);
        content.add(createMainGrid(), c);
        c.gridy++;
        c.insets = new Insets(0, 0, 13, 0);
        content.add(createActions(), c);
        c.gridy++;
        c.insets = new Insets(0, 0, 0, 0);
        content.add(createEncouragement(), c);
        c.gridy++;
        c.weighty = 1;
        content.add(Box.createGlue(), c);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(PAGE);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        surface.add(scroll, BorderLayout.CENTER);
        surface.revalidate();
        surface.repaint();
    }

    public void setUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username must not be blank");
        }
        this.username = username.trim();
        refreshDashboard();
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setOpaque(false);
        JPanel greeting = new JPanel();
        greeting.setOpaque(false);
        greeting.setLayout(new BoxLayout(greeting, BoxLayout.Y_AXIS));
        JLabel title = label("Good Morning, " + username + "!", 20, Font.BOLD, TEXT);
        JLabel subtitle = label("Let's organize your tasks and make today productive.", 10, Font.PLAIN, MUTED);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        greeting.add(title);
        greeting.add(Box.createVerticalStrut(2));
        greeting.add(subtitle);
        header.add(greeting, BorderLayout.CENTER);

        header.setPreferredSize(new Dimension(700, 42));
        return header;
    }

    private JPanel createSummaryCards() {
        List<Task> tasks = appController.getTaskController().getTasks();
        int completed = (int) tasks.stream().filter(Task::isCompleted).count();
        int inProgress = (int) tasks.stream()
                .filter(task -> task.getStatus() == Task.Status.IN_PROGRESS)
                .count();
        int overdue = appController.getDashboardController().getDueTaskCount(LocalDateTime.now());

        JPanel cards = new JPanel(new GridLayout(1, 4, 11, 0));
        cards.setOpaque(false);
        cards.setPreferredSize(new Dimension(700, 76));
        cards.setMinimumSize(new Dimension(500, 76));
        cards.add(summaryCard("Total Tasks", Integer.toString(tasks.size()),
                "Registered this semester", new Color(0xE0EAD8), GREEN, new DocumentIcon(),
                TaskListPanel.Filter.ALL));
        cards.add(summaryCard("Completed", Integer.toString(completed),
                "Great work so far", BLUE_TINT, BLUE, new CheckIcon(), TaskListPanel.Filter.COMPLETED));
        cards.add(summaryCard("In Progress", Integer.toString(inProgress),
                "Currently working on", ORANGE_TINT, ORANGE, new ClockIcon(), TaskListPanel.Filter.IN_PROGRESS));
        cards.add(summaryCard("Overdue", Integer.toString(overdue),
                "Past their deadline", RED_TINT, RED, new AlertIcon(), TaskListPanel.Filter.OVERDUE));
        return cards;
    }

    private JPanel summaryCard(String title, String value, String note, Color background, Color accent,
                               IconPainter icon, TaskListPanel.Filter filter) {
        Card card = new Card(background, 15);
        card.setLayout(new BorderLayout(8, 0));
        card.setBorder(new EmptyBorder(9, 12, 8, 10));
        JPanel iconHolder = new JPanel(new GridBagLayout());
        iconHolder.setOpaque(false);
        IconTile tile = new IconTile(icon, CARD, accent);
        iconHolder.add(tile);
        card.add(iconHolder, BorderLayout.WEST);

        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        JLabel number = label(value, 23, Font.BOLD, accent.darker());
        JLabel heading = label(title, 9, Font.BOLD, TEXT);
        JLabel detail = label(note, 8, Font.PLAIN, MUTED);
        number.setAlignmentX(Component.LEFT_ALIGNMENT);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        detail.setAlignmentX(Component.LEFT_ALIGNMENT);
        copy.add(number);
        copy.add(heading);
        copy.add(detail);
        card.add(copy, BorderLayout.CENTER);
        card.setToolTipText("Klik untuk melihat daftar " + title.toLowerCase(Locale.ROOT));
        bindTaskFilter(card, filter);
        return card;
    }

    private void bindTaskFilter(Component component, TaskListPanel.Filter filter) {
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        component.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                taskFilterListener.accept(filter);
            }
        });
        if (component instanceof java.awt.Container) {
            for (Component child : ((java.awt.Container) component).getComponents()) {
                bindTaskFilter(child, filter);
            }
        }
    }

    private JPanel createMainGrid() {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.gridx = 0;
        c.weightx = 1.65;
        c.insets = new Insets(0, 0, 0, 12);
        Card deadlines = upcomingDeadlines();
        deadlines.setPreferredSize(new Dimension(435, 274));
        grid.add(deadlines, c);
        c.gridx = 1;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 0, 0);
        grid.add(createRightColumn(), c);
        grid.setPreferredSize(new Dimension(700, 322));
        grid.setMinimumSize(new Dimension(500, 300));
        return grid;
    }

    private Card upcomingDeadlines() {
        Card card = card("Upcoming Deadlines", createTextButton("View All", GREEN_TINT, GREEN,
                () -> taskFilterListener.accept(TaskListPanel.Filter.ALL)));
        JPanel list = new JPanel(new GridBagLayout());
        list.setOpaque(false);
        List<Task> upcoming = appController.getTaskController().getPendingTasks().stream()
                .filter(task -> task.getDueDate() != null)
                .sorted(Comparator.comparing(Task::getDueDate))
                .limit(5)
                .toList();
        if (upcoming.isEmpty()) {
            list.add(label("No upcoming deadlines.", 11, Font.PLAIN, MUTED));
        } else {
            for (int i = 0; i < upcoming.size(); i++) {
                addDeadlineRow(list, upcoming.get(i), i * 2);
                if (i < upcoming.size() - 1) {
                    GridBagConstraints separator = new GridBagConstraints();
                    separator.gridx = 0;
                    separator.gridy = i * 2 + 1;
                    separator.gridwidth = 4;
                    separator.weightx = 1;
                    separator.fill = GridBagConstraints.HORIZONTAL;
                    list.add(separator(), separator);
                }
            }
        }
        card.add(list, BorderLayout.CENTER);
        return card;
    }

    private void addDeadlineRow(JPanel list, Task task, int row) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.insets = new Insets(5, 0, 5, 7);
        c.gridx = 0;
        c.weightx = 1.5;
        JPanel taskInfo = new JPanel();
        taskInfo.setOpaque(false);
        taskInfo.setLayout(new BoxLayout(taskInfo, BoxLayout.Y_AXIS));
        JLabel title = label(task.getTitle(), 10, Font.BOLD, TEXT);
        String project = task.getProject().isBlank() ? "Student project" : task.getProject();
        JLabel subtitle = label(project, 8, Font.PLAIN, MUTED);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        taskInfo.add(title);
        taskInfo.add(Box.createVerticalStrut(2));
        taskInfo.add(subtitle);
        list.add(centerCell(taskInfo), c);

        c.gridx = 1;
        c.weightx = 1.1;
        list.add(centerCell(deadlineText(task.getDueDate())), c);

        c.gridx = 2;
        c.anchor = GridBagConstraints.CENTER;
        c.fill = GridBagConstraints.NONE;
        c.weightx = 0;
        list.add(new Pill(task.getPriority().toString(), priorityFill(task.getPriority()),
                priorityColor(task.getPriority())), c);

        c.gridx = 3;
        c.insets = new Insets(5, 2, 5, 0);
        list.add(new Pill(statusText(task), statusFill(task), statusColor(task)), c);
    }

    private JPanel centerCell(Component content) {
        JPanel cell = new JPanel(new GridBagLayout());
        cell.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        cell.add(content, c);
        return cell;
    }

    private JPanel deadlineText(LocalDateTime due) {
        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        copy.add(label(due.format(DEADLINE_FORMAT), 8, Font.PLAIN, TEXT));
        copy.add(Box.createVerticalStrut(2));
        copy.add(label(timeRemaining(due), 8, Font.BOLD,
                Duration.between(LocalDateTime.now(), due).toMinutes() < 24 * 60 ? RED : MUTED));
        return copy;
    }

    private JPanel createRightColumn() {
        JPanel column = new JPanel(new GridBagLayout());
        column.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.BOTH;
        c.weightx = 1;
        c.weighty = 1;
        c.gridy = 0;
        c.insets = new Insets(0, 0, 12, 0);
        Card daily = dailyProgressCard();
        daily.setPreferredSize(new Dimension(260, 128));
        column.add(daily, c);
        c.gridy = 1;
        c.insets = new Insets(0, 0, 0, 0);
        Card priorities = priorityCard();
        priorities.setPreferredSize(new Dimension(260, 181));
        column.add(priorities, c);
        return column;
    }

    private Card dailyProgressCard() {
        Card card = card("Daily Progress", null);
        JPanel content = new JPanel(new BorderLayout(11, 0));
        content.setOpaque(false);
        content.add(new Donut(50), BorderLayout.WEST);
        JPanel labels = new JPanel();
        labels.setOpaque(false);
        labels.setLayout(new BoxLayout(labels, BoxLayout.Y_AXIS));
        labels.add(Box.createVerticalGlue());
        labels.add(label("Daily target: 4 tasks", 9, Font.PLAIN, TEXT));
        labels.add(Box.createVerticalStrut(7));
        labels.add(label("Done today: 2", 9, Font.PLAIN, TEXT));
        labels.add(Box.createVerticalStrut(7));
        labels.add(label("Remaining: 2", 9, Font.PLAIN, TEXT));
        labels.add(Box.createVerticalGlue());
        content.add(labels, BorderLayout.CENTER);
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private Card priorityCard() {
        Card card = card("Priority Tasks", null);
        JPanel rows = new JPanel();
        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        int high = countPriority(Task.Priority.HIGH);
        int medium = countPriority(Task.Priority.MEDIUM);
        int low = countPriority(Task.Priority.LOW);
        rows.add(priorityRow("High Priority", high, RED_TINT, RED));
        rows.add(Box.createVerticalStrut(7));
        rows.add(priorityRow("Medium Priority", medium, ORANGE_TINT, ORANGE));
        rows.add(Box.createVerticalStrut(7));
        rows.add(priorityRow("Low Priority", low, GREEN_TINT, GREEN));
        card.add(rows, BorderLayout.CENTER);
        return card;
    }

    private JPanel priorityRow(String title, int count, Color fill, Color accent) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBackground(fill);
        row.setBorder(new EmptyBorder(7, 9, 7, 9));
        row.add(new Dot(accent), BorderLayout.WEST);
        row.add(label(title, 9, Font.BOLD, accent.darker()), BorderLayout.CENTER);
        row.add(label(Integer.toString(count), 14, Font.BOLD, TEXT), BorderLayout.EAST);
        row.setOpaque(false);
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(new CardRow(fill, row), BorderLayout.CENTER);
        wrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        wrapper.setPreferredSize(new Dimension(240, 38));
        return wrapper;
    }

    private JPanel createActions() {
        JPanel actions = new JPanel(new GridLayout(1, 4, 11, 0));
        actions.setOpaque(false);
        actions.setPreferredSize(new Dimension(700, 48));
        actions.add(actionButton("Add New Task", GREEN_LIGHT, TEXT, new AddIcon(), this::showAddTaskDialog));
        actions.add(actionButton("View All Tasks", CARD, TEXT, new ListIcon(),
                () -> taskFilterListener.accept(TaskListPanel.Filter.ALL)));
        actions.add(actionButton("Mark Completed", CARD, TEXT,
                new MarkCompletedIcon(), this::markNextTaskCompleted));
        actions.add(actionButton("Edit Task", CARD, TEXT, new EditIcon(), this::showEditTaskDialog));
        return actions;
    }

    private JPanel createEncouragement() {
        Card banner = new Card(new Color(0xDCE8D5), 14);
        banner.setLayout(new BorderLayout(12, 0));
        banner.setBorder(new EmptyBorder(12, 17, 12, 15));
        JPanel message = new JPanel();
        message.setOpaque(false);
        message.setLayout(new BoxLayout(message, BoxLayout.Y_AXIS));
        JLabel title = label("Small progress is still progress!", 15, Font.BOLD, TEXT);
        JLabel note = label("Finish one thing, take a breath, then pick the next.", 9, Font.PLAIN, MUTED);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        note.setAlignmentX(Component.LEFT_ALIGNMENT);
        message.add(title);
        message.add(Box.createVerticalStrut(3));
        message.add(note);
        banner.add(message, BorderLayout.CENTER);
        banner.add(new PlantIcon(), BorderLayout.EAST);
        banner.setPreferredSize(new Dimension(700, 68));
        return banner;
    }

    private int countPriority(Task.Priority priority) {
        return (int) appController.getTaskController().getTasks().stream()
                .filter(task -> task.getPriority() == priority)
                .filter(task -> !task.isCompleted())
                .count();
    }

    private String timeRemaining(LocalDateTime due) {
        long hours = Duration.between(LocalDateTime.now(), due).toHours();
        if (hours < 0) {
            return "Past deadline";
        }
        if (hours < 24) {
            return hours + " hours left";
        }
        long days = hours / 24;
        return days + (days == 1 ? " day left" : " days left");
    }

    private String statusText(Task task) {
        if (task.isCompleted()) {
            return "Completed";
        }
        if (task.getDueDate() != null && task.getDueDate().isBefore(LocalDateTime.now())) {
            return "Overdue";
        }
        return task.getStatus() == Task.Status.IN_PROGRESS ? "In Progress" : "Not Started";
    }

    private Color statusFill(Task task) {
        String status = statusText(task);
        if ("In Progress".equals(status)) {
            return ORANGE_TINT;
        }
        if ("Overdue".equals(status)) {
            return RED_TINT;
        }
        if ("Completed".equals(status)) {
            return GREEN_TINT;
        }
        return new Color(0xE9E4D9);
    }

    private Color statusColor(Task task) {
        String status = statusText(task);
        if ("In Progress".equals(status)) {
            return ORANGE;
        }
        if ("Overdue".equals(status)) {
            return RED;
        }
        if ("Completed".equals(status)) {
            return GREEN;
        }
        return MUTED;
    }

    private Color priorityFill(Task.Priority priority) {
        if (priority == Task.Priority.HIGH) {
            return RED_TINT;
        }
        if (priority == Task.Priority.MEDIUM) {
            return ORANGE_TINT;
        }
        return GREEN_TINT;
    }

    private Color priorityColor(Task.Priority priority) {
        if (priority == Task.Priority.HIGH) {
            return RED;
        }
        if (priority == Task.Priority.MEDIUM) {
            return ORANGE;
        }
        return GREEN;
    }

    private Card card(String title, Component trailing) {
        Card card = new Card(CARD, 15);
        card.setLayout(new BorderLayout(0, 9));
        card.setBorder(new EmptyBorder(13, 14, 11, 14));
        JPanel header = new JPanel(new BorderLayout(7, 0));
        header.setOpaque(false);
        header.add(label(title, 12, Font.BOLD, TEXT), BorderLayout.CENTER);
        if (trailing != null) {
            header.add(trailing, BorderLayout.EAST);
        }
        card.add(header, BorderLayout.NORTH);
        return card;
    }

    private JButton createTextButton(String title, Color fill, Color color, Runnable action) {
        RoundButton button = new RoundButton(title, fill, color);
        button.setFont(new Font("Segoe UI", Font.BOLD, 8));
        button.setPreferredSize(new Dimension(58, 24));
        button.addActionListener(event -> action.run());
        return button;
    }

    private JButton actionButton(String title, Color fill, Color color, IconPainter painter, Runnable action) {
        RoundButton button = new RoundButton(title, fill, color, true);
        button.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        button.setIcon(new LineActionIcon(painter, color));
        button.addActionListener(event -> action.run());
        return button;
    }

    private static void paintSoftShadow(Graphics2D graphics, double x, double y,
                                        double width, double height, int radius) {
        graphics.setColor(Theme.SHADOW_SOFT_1);
        graphics.fill(new RoundRectangle2D.Double(
                x - 4, y - 4, width + 8, height + 8, radius + 8, radius + 8));
        graphics.setColor(Theme.SHADOW_SOFT_2);
        graphics.fill(new RoundRectangle2D.Double(
                x - 3, y - 3, width + 6, height + 6, radius + 6, radius + 6));
        graphics.setColor(Theme.SHADOW_SOFT_3);
        graphics.fill(new RoundRectangle2D.Double(
                x - 2, y - 2, width + 4, height + 4, radius + 4, radius + 4));
        graphics.setColor(Theme.SHADOW_SOFT_4);
        graphics.fill(new RoundRectangle2D.Double(
                x - 1, y - 1, width + 2, height + 2, radius + 2, radius + 2));
    }

    private JPanel separator() {
        JPanel line = new JPanel();
        line.setBackground(BORDER);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(1, 1));
        return line;
    }

    private void showAddTaskDialog() {
        showTaskDialog(null);
    }

    private void showEditTaskDialog() {
        Task task = appController.getTaskController().getPendingTasks().stream()
                .min(Comparator.comparing(Task::getDueDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);
        if (task == null) {
            JOptionPane.showMessageDialog(this, "There are no pending tasks to edit.",
                    "Edit Task", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        showTaskDialog(task);
    }

    private void showTaskDialog(Task existing) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                existing == null ? "Add New Task" : "Edit Task", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(CARD);
        form.setBorder(new EmptyBorder(18, 20, 10, 20));
        JTextField title = new JTextField(existing == null ? "" : existing.getTitle(), 24);
        JTextField due = new JTextField(existing == null
                ? LocalDate.now().plusDays(1).format(DATE_INPUT)
                : existing.getDueDate().toLocalDate().format(DATE_INPUT), 24);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(5, 0, 5, 10);
        form.add(label("Task title", 12, Font.BOLD, TEXT), c);
        c.gridy = 1;
        form.add(label("Deadline (yyyy-MM-dd)", 12, Font.BOLD, TEXT), c);
        c.gridx = 1;
        c.gridy = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 0, 5, 0);
        form.add(title, c);
        c.gridy = 1;
        form.add(due, c);

        RoundButton save = new RoundButton("Save", GREEN, Color.WHITE);
        save.addActionListener(event -> {
            if (title.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "Enter a task title.", "Invalid Task",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                LocalDate deadline = LocalDate.parse(due.getText().trim(), DATE_INPUT);
                if (existing == null) {
                    appController.getTaskController().addTask(title.getText().trim(), "",
                            deadline.atTime(23, 59), Task.Priority.MEDIUM);
                } else {
                    existing.setTitle(title.getText().trim());
                    existing.setDueDate(deadline.atTime(23, 59));
                    appController.getTaskController().updateTask(existing);
                }
                dialog.dispose();
                refreshDashboard();
            } catch (DateTimeParseException exception) {
                JOptionPane.showMessageDialog(dialog, "Use the date format yyyy-MM-dd.", "Invalid Deadline",
                        JOptionPane.WARNING_MESSAGE);
            }
        });
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        footer.add(save);
        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void markNextTaskCompleted() {
        Task task = appController.getTaskController().getPendingTasks().stream()
                .min(Comparator.comparing(Task::getDueDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);
        if (task == null) {
            JOptionPane.showMessageDialog(this, "All tasks are already completed.",
                    "Mark Completed", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        appController.getTaskController().markCompleted(task.getId(), true);
        refreshDashboard();
    }

    private static JLabel label(String value, int size, int style, Color color) {
        JLabel label = new JLabel(value);
        label.setFont(new Font("Segoe UI", style, size));
        label.setForeground(color);
        return label;
    }

    private static final class Card extends JPanel {
        private final Color fill;
        private final int radius;

        Card(Color fill, int radius) {
            this.fill = fill;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double x = 4.5;
            double y = 4.5;
            double width = getWidth() - 9.0;
            double height = getHeight() - 9.0;
            paintSoftShadow(g, x, y, width, height, radius);
            RoundRectangle2D shape = new RoundRectangle2D.Double(x, y,
                    width, height, radius, radius);
            g.setColor(fill);
            g.fill(shape);
            g.setColor(BORDER);
            g.draw(shape);
            g.dispose();
        }
    }

    private static final class CardRow extends JPanel {
        private final Color fill;

        CardRow(Color fill, Component child) {
            this.fill = fill;
            setLayout(new BorderLayout());
            setOpaque(false);
            setBorder(new EmptyBorder(0, 0, 0, 0));
            add(child, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 11, 11));
            g.dispose();
        }
    }

    private static final class Pill extends JComponent {
        private final String title;
        private final Color fill;
        private final Color color;

        Pill(String title, Color fill, Color color) {
            this.title = title;
            this.fill = fill;
            this.color = color;
            setPreferredSize(new Dimension(Math.max(38, title.length() * 5 + 13), 18));
            setMinimumSize(getPreferredSize());
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15);
            g.setColor(color);
            g.setFont(new Font("Segoe UI", Font.BOLD, 8));
            int x = (getWidth() - g.getFontMetrics().stringWidth(title)) / 2;
            int y = (getHeight() + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2;
            g.drawString(title, x, y);
            g.dispose();
        }
    }

    private static final class RoundButton extends JButton {
        private final Color fill;
        private final Color foreground;
        private final boolean shadow;

        RoundButton(String title, Color fill, Color foreground) {
            this(title, fill, foreground, false);
        }

        RoundButton(String title, Color fill, Color foreground, boolean shadow) {
            super(title);
            this.fill = fill;
            this.foreground = foreground;
            this.shadow = shadow;
            setFont(new Font("Segoe UI", Font.BOLD, 9));
            setForeground(foreground);
            setBorder(shadow ? new EmptyBorder(10, 13, 10, 13) : new EmptyBorder(6, 9, 6, 9));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(104, shadow ? 44 : 35));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color background = getModel().isRollover() ? fill.darker() : fill;
            if (shadow) {
                double x = 4.5;
                double y = 4.5;
                double width = getWidth() - 9.0;
                double height = getHeight() - 9.0;
                paintSoftShadow(g, x, y, width, height, 12);
                RoundRectangle2D shape = new RoundRectangle2D.Double(x, y, width, height, 12, 12);
                g.setColor(background);
                g.fill(shape);
                g.setColor(BORDER);
                g.draw(shape);
            } else {
                g.setColor(background);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            }
            Icon icon = getIcon();
            if (icon != null && getText().isEmpty()) {
                icon.paintIcon(this, g, (getWidth() - icon.getIconWidth()) / 2,
                        (getHeight() - icon.getIconHeight()) / 2);
            } else {
                g.setFont(getFont());
                g.setColor(foreground);
                int textWidth = g.getFontMetrics().stringWidth(getText());
                int iconWidth = icon == null ? 0 : icon.getIconWidth() + 6;
                int groupWidth = textWidth + iconWidth;
                int x = (getWidth() - groupWidth) / 2;
                int y = (getHeight() + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2;
                if (icon != null) {
                    icon.paintIcon(this, g, x, (getHeight() - icon.getIconHeight()) / 2);
                    x += iconWidth;
                }
                g.drawString(getText(), x, y);
            }
            g.dispose();
        }
    }

    private static final class LineActionIcon implements javax.swing.Icon {
        private final IconPainter painter;
        private final Color color;

        LineActionIcon(IconPainter painter, Color color) {
            this.painter = painter;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return painter.size();
        }

        @Override
        public int getIconHeight() {
            return painter.size();
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color);
            g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            painter.paint(g, x, y);
            g.dispose();
        }
    }

    private abstract static class IconPainter {
        abstract void paint(Graphics2D g, int x, int y);

        int size() {
            return 14;
        }
    }

    private static final class IconTile extends JComponent {
        private final IconPainter icon;
        private final Color background;
        private final Color foreground;

        IconTile(IconPainter icon, Color background, Color foreground) {
            this.icon = icon;
            this.background = background;
            this.foreground = foreground;
            setPreferredSize(new Dimension(29, 29));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(background);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 9, 9);
            g.setColor(foreground);
            g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            icon.paint(g, 7, 7);
            g.dispose();
        }
    }

    private static final class DocumentIcon extends IconPainter {
        @Override
        public void paint(Graphics2D g, int x, int y) {
            g.drawRoundRect(x + 2, y + 1, 11, 15, 2, 2);
            g.drawLine(x + 5, y + 6, x + 10, y + 6);
            g.drawLine(x + 5, y + 9, x + 10, y + 9);
            g.drawLine(x + 5, y + 12, x + 9, y + 12);
        }
    }

    private static final class CheckIcon extends IconPainter {
        @Override
        public void paint(Graphics2D g, int x, int y) {
            g.drawOval(x + 1, y + 1, 13, 13);
            g.drawLine(x + 4, y + 8, x + 7, y + 11);
            g.drawLine(x + 7, y + 11, x + 12, y + 5);
        }
    }

    private static final class MarkCompletedIcon extends IconPainter {
        @Override
        public void paint(Graphics2D g, int x, int y) {
            Graphics2D icon = (Graphics2D) g.create();
            icon.translate(x, y);
            icon.scale(size() / 24.0, size() / 24.0);
            icon.setColor(new Color(0x7A5C46));
            icon.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            Path2D circle = new Path2D.Double();
            circle.moveTo(22, 11.08);
            circle.lineTo(22, 12);
            circle.curveTo(22, 17.52, 17.52, 22, 12, 22);
            circle.curveTo(6.48, 22, 2, 17.52, 2, 12);
            circle.curveTo(2, 6.48, 6.48, 2, 12, 2);
            circle.curveTo(15.05, 2, 17.75, 3.37, 19.54, 5.51);
            icon.draw(circle);

            Path2D check = new Path2D.Double();
            check.moveTo(22, 4);
            check.lineTo(12, 14);
            check.lineTo(9, 11);
            icon.draw(check);
            icon.dispose();
        }

        @Override
        public int size() {
            return 20;
        }
    }

    private static final class AddIcon extends IconPainter {
        @Override
        public void paint(Graphics2D g, int x, int y) {
            g.drawLine(x + 7, y + 2, x + 7, y + 12);
            g.drawLine(x + 2, y + 7, x + 12, y + 7);
        }
    }

    private static final class ListIcon extends IconPainter {
        @Override
        public void paint(Graphics2D g, int x, int y) {
            Graphics2D icon = (Graphics2D) g.create();
            icon.translate(x, y);
            icon.scale(size() / 24.0, size() / 24.0);
            icon.setColor(new Color(0x7A5C46));
            icon.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D path = new Path2D.Double();
            path.moveTo(8, 6);
            path.lineTo(20, 6);
            path.moveTo(8, 12);
            path.lineTo(20, 12);
            path.moveTo(8, 18);
            path.lineTo(20, 18);
            path.moveTo(4, 6);
            path.lineTo(4.01, 6);
            path.moveTo(4, 12);
            path.lineTo(4.01, 12);
            path.moveTo(4, 18);
            path.lineTo(4.01, 18);
            icon.draw(path);
            icon.dispose();
        }

        @Override
        public int size() {
            return 20;
        }
    }

    private static final class EditIcon extends IconPainter {
        @Override
        public void paint(Graphics2D g, int x, int y) {
            Graphics2D icon = (Graphics2D) g.create();
            icon.translate(x, y);
            icon.scale(size() / 24.0, size() / 24.0);
            icon.setColor(new Color(0x7A5C46));
            icon.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D path = new Path2D.Double();
            path.moveTo(4, 20);
            path.lineTo(8, 20);
            path.lineTo(19, 9);
            path.curveTo(20.1, 7.9, 16.1, 3.9, 15, 5);
            path.lineTo(4, 16);
            path.closePath();
            icon.draw(path);
            icon.dispose();
        }

        @Override
        public int size() {
            return 20;
        }
    }

    private static final class ClockIcon extends IconPainter {
        @Override
        public void paint(Graphics2D g, int x, int y) {
            g.drawOval(x + 1, y + 1, 13, 13);
            g.drawLine(x + 8, y + 4, x + 8, y + 8);
            g.drawLine(x + 8, y + 8, x + 11, y + 10);
        }
    }

    private static final class AlertIcon extends IconPainter {
        @Override
        public void paint(Graphics2D g, int x, int y) {
            g.drawLine(x + 8, y + 1, x + 15, y + 14);
            g.drawLine(x + 15, y + 14, x + 1, y + 14);
            g.drawLine(x + 1, y + 14, x + 8, y + 1);
            g.drawLine(x + 8, y + 5, x + 8, y + 9);
            g.fill(new Ellipse2D.Double(x + 7, y + 11, 2, 2));
        }
    }

    private static final class Donut extends JComponent {
        private final int percent;

        Donut(int percent) {
            this.percent = percent;
            setPreferredSize(new Dimension(82, 82));
            setMinimumSize(new Dimension(66, 66));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int size = Math.min(getWidth(), getHeight()) - 9;
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;
            g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(0xE8E2D6));
            g.drawArc(x + 4, y + 4, size - 8, size - 8, 90, -360);
            g.setColor(GREEN);
            g.drawArc(x + 4, y + 4, size - 8, size - 8, 90, -(int) (360 * percent / 100.0));
            g.setColor(TEXT);
            g.setFont(new Font("Segoe UI", Font.BOLD, 16));
            String value = percent + "%";
            g.drawString(value, (getWidth() - g.getFontMetrics().stringWidth(value)) / 2,
                    getHeight() / 2 + 2);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 7));
            String caption = "completed";
            g.drawString(caption, (getWidth() - g.getFontMetrics().stringWidth(caption)) / 2,
                    getHeight() / 2 + 12);
            g.dispose();
        }
    }

    private static final class Dot extends JComponent {
        private final Color color;

        Dot(Color color) {
            this.color = color;
            setPreferredSize(new Dimension(8, 8));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            graphics.setColor(color);
            graphics.fillOval(1, 1, 6, 6);
        }
    }

    private static final class PlantIcon extends JComponent {
        PlantIcon() {
            setPreferredSize(new Dimension(34, 42));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(GREEN);
            g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.drawLine(17, 24, 17, 8);
            g.fillOval(5, 9, 12, 7);
            g.fillOval(17, 5, 12, 7);
            g.setColor(new Color(0xE7B18D));
            g.fillRoundRect(7, 24, 20, 13, 3, 3);
            g.dispose();
        }
    }

    private static final class DashboardContent extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return Math.max(16, visibleRect.height - 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
