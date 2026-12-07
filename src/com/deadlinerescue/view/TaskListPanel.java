package com.deadlinerescue.view;

import com.deadlinerescue.controller.AppController;
import com.deadlinerescue.controller.PriorityController;
import com.deadlinerescue.model.Task;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/** Task list: shows every task; clicking a row opens its Task Detail page. */
public class TaskListPanel extends JPanel {
    public enum Filter {
        ALL("Semua Tugas"),
        COMPLETED("Tugas Selesai"),
        IN_PROGRESS("Tugas Dalam Proses"),
        OVERDUE("Tugas Terlambat");

        private final String heading;

        Filter(String heading) {
            this.heading = heading;
        }
    }

    private static final int W_STATUS = 110;
    private static final int W_PROGRESS = 80;
    private static final int W_SCORE = 60;
    private static final int W_EDIT = 64;
    private static final int W_COMPLETE = 108;
    private static final int W_ACTIONS = W_COMPLETE + W_EDIT + 6;

    private final AppController appController;
    private final Consumer<Task> taskOpener;
    private final ScrollContent content = new ScrollContent();
    private Filter filter = Filter.ALL;

    public TaskListPanel(AppController appController, Consumer<Task> taskOpener) {
        this.appController = appController;
        this.taskOpener = taskOpener;
        setLayout(new BorderLayout());
        setBackground(Theme.BG_APP);

        content.setLayout(new BorderLayout());
        content.setBackground(Theme.BG_APP);
        content.setBorder(new EmptyBorder(18, 24, 16, 24));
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

    /** Rebuilds the list (pending tasks first by deadline, completed ones last). */
    public void refresh() {
        content.removeAll();
        LocalDateTime now = LocalDateTime.now();
        List<Task> tasks = appController.getTaskController().getTasks().stream()
                .filter(task -> matchesFilter(task, now))
                .sorted(Comparator.comparing(Task::isCompleted)
                        .thenComparing(Task::getDueDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        JPanel body = new JPanel(new StackLayout(0));
        body.setOpaque(false);
        JLabel heading = new JLabel(filter.heading + " (" + tasks.size() + ")");
        heading.setFont(Theme.font(16, Font.BOLD));
        heading.setForeground(Theme.TEXT);
        JLabel hint = new JLabel("Klik tugas untuk melihat detail, atau tombol Edit untuk mengubahnya.");
        hint.setFont(Theme.font(12, Font.PLAIN));
        hint.setForeground(Theme.TEXT_MUTED);
        JPanel titles = new JPanel(new StackLayout(4));
        titles.setOpaque(false);
        titles.add(heading);
        titles.add(hint);
        ActionButton add = new ActionButton("+ Tambah Task", Theme.SAGE, Theme.WHITE, false);
        add.addActionListener(event -> {
            if (TaskEditDialog.show(this, appController, null) != null) {
                refresh();
            }
        });
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(titles, BorderLayout.CENTER);
        top.add(add, BorderLayout.EAST);
        body.add(top);
        body.add(LayoutUtil.gap(10));

        if (tasks.isEmpty()) {
            JLabel empty = new JLabel("Belum ada tugas.", SwingConstants.CENTER);
            empty.setFont(Theme.font(14, Font.PLAIN));
            empty.setForeground(Theme.TEXT_MUTED);
            body.add(empty, StackLayout.FILL);
        } else {
            body.add(createColumnHeader());
            for (Task task : tasks) {
                body.add(createRow(task, now));
            }
            body.add(new JPanel() {
                {
                    setOpaque(false);
                }
            }, StackLayout.FILL);
        }
        content.add(body, BorderLayout.CENTER);
        content.revalidate();
        content.repaint();
    }

    public void setFilter(Filter filter) {
        this.filter = filter == null ? Filter.ALL : filter;
        refresh();
    }

    private boolean matchesFilter(Task task, LocalDateTime now) {
        switch (filter) {
            case COMPLETED:
                return task.isCompleted();
            case IN_PROGRESS:
                return !task.isCompleted() && task.getStatus() == Task.Status.IN_PROGRESS;
            case OVERDUE:
                return !task.isCompleted() && task.getDueDate() != null && task.getDueDate().isBefore(now);
            case ALL:
            default:
                return true;
        }
    }

    private JPanel createColumnHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(0, 16, 2, 16));
        header.add(muted("Tugas", SwingConstants.LEFT), BorderLayout.CENTER);
        JPanel right = new JPanel(new BorderLayout(8, 0));
        right.setOpaque(false);
        right.add(rightCells(muted("Status", SwingConstants.LEFT), muted("Progress", SwingConstants.CENTER),
                muted("Skor", SwingConstants.CENTER)), BorderLayout.CENTER);
        JPanel actionsSpacer = new JPanel();
        actionsSpacer.setOpaque(false);
        right.add(LayoutUtil.fixedWidth(actionsSpacer, W_ACTIONS), BorderLayout.EAST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel createRow(Task task, LocalDateTime now) {
        PriorityController priority = appController.getPriorityController();
        RoundedPanel row = new RoundedPanel(Theme.CARD, 10);
        row.setLayout(new BorderLayout(8, 0));
        row.setBorder(new EmptyBorder(10, 16, 10, 16));

        JLabel title = new JLabel(task.getTitle());
        title.setFont(Theme.font(14, Font.BOLD));
        title.setForeground(task.isCompleted() ? Theme.TEXT_MUTED : Theme.TEXT);
        String project = task.getProject().isEmpty() ? "" : task.getProject() + "  \u2022  ";
        JLabel info = new JLabel(project + (task.isCompleted() ? "Selesai" : PriorityController.dueLabel(task, now)));
        info.setFont(Theme.font(12, Font.PLAIN));
        boolean critical = !task.isCompleted() && PriorityController.hoursLeft(task, now) < 12;
        info.setForeground(critical ? Theme.RED : Theme.TEXT_MUTED);
        JPanel name = new JPanel(new StackLayout(2));
        name.setOpaque(false);
        name.add(title);
        name.add(info);
        row.add(name, BorderLayout.CENTER);

        JLabel status = new JLabel(task.getStatus().getLabel());
        status.setFont(Theme.font(12, Font.BOLD));
        status.setForeground(statusColor(task.getStatus()));
        JLabel progress = new JLabel(task.getProgressPercent() + "%", SwingConstants.CENTER);
        progress.setFont(Theme.font(13, Font.PLAIN));
        progress.setForeground(Theme.TEXT);
        JLabel score = new JLabel(task.isCompleted() ? "-" : String.valueOf(priority.calculateScore(task, now)),
                SwingConstants.CENTER);
        score.setFont(Theme.font(14, Font.BOLD));
        score.setForeground(Theme.TEXT);
        ActionButton edit = new ActionButton("Edit", Theme.TAN, Theme.TEXT, false);
        edit.setPreferredSize(new Dimension(W_EDIT, 30));
        edit.addActionListener(event -> {
            if (TaskEditDialog.show(this, appController, task) != null) {
                refresh();
            }
        });
        ActionButton complete = new ActionButton("Complete", Theme.SAGE_LIGHT, Theme.TEXT, false);
        complete.setIcon(IconFactory.icon(IconFactory.Type.CHECK, Theme.SAGE));
        complete.setIconTextGap(4);
        complete.setPreferredSize(new Dimension(W_COMPLETE, 30));
        complete.setEnabled(!task.isCompleted());
        complete.setToolTipText(task.isCompleted() ? "Task already completed" : "Mark task completed");
        complete.addActionListener(event -> {
            appController.getTaskController().markCompleted(task.getId(), true);
            refresh();
        });
        JPanel rowActions = new JPanel(new BorderLayout(6, 0));
        rowActions.setOpaque(false);
        rowActions.add(complete, BorderLayout.WEST);
        rowActions.add(edit, BorderLayout.EAST);
        JPanel right = new JPanel(new BorderLayout(8, 0));
        right.setOpaque(false);
        right.add(rightCells(status, progress, score), BorderLayout.CENTER);
        right.add(LayoutUtil.fixedWidth(rowActions, W_ACTIONS), BorderLayout.EAST);
        row.add(right, BorderLayout.EAST);

        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                taskOpener.accept(task);
            }
        });
        return row;
    }

    private JPanel rightCells(JLabel status, JLabel progress, JLabel score) {
        JPanel cells = new JPanel(new BorderLayout());
        cells.setOpaque(false);
        cells.add(LayoutUtil.fixedWidth(status, W_STATUS), BorderLayout.WEST);
        JPanel rest = new JPanel(new BorderLayout());
        rest.setOpaque(false);
        rest.add(LayoutUtil.fixedWidth(progress, W_PROGRESS), BorderLayout.WEST);
        rest.add(LayoutUtil.fixedWidth(score, W_SCORE), BorderLayout.CENTER);
        cells.add(rest, BorderLayout.CENTER);
        return cells;
    }

    private JLabel muted(String text, int alignment) {
        JLabel label = new JLabel(text, alignment);
        label.setFont(Theme.font(12, Font.PLAIN));
        label.setForeground(Theme.TEXT_MUTED);
        return label;
    }

    private Color statusColor(Task.Status status) {
        switch (status) {
            case IN_PROGRESS:
                return Theme.SAGE;
            case COMPLETED:
                return new Color(0x4B8A55);
            case ON_HOLD:
                return new Color(0xB97534);
            case OVERDUE:
                return Theme.RED;
            default:
                return Theme.TEXT_MUTED;
        }
    }
}
