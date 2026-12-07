package com.deadlinerescue.view;

import com.deadlinerescue.controller.AppController;
import com.deadlinerescue.model.Task;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Main application window and page navigation. */
public class MainFrame extends JFrame {
    private static final String DASHBOARD = "dashboard";
    private static final String PRIORITY = "priority";
    private static final String FOCUS = "focus";
    private static final String TASKS = "tasks";
    private static final String STATISTICS = "statistics";
    private static final String SETTINGS = "settings";
    private static final String TASK_DETAIL = "taskdetail";
    private static final String LOGIN = "login";
    private static final String WORKSPACE = "workspace";

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel pages = new JPanel(cardLayout);
    private final CardLayout rootCardLayout = new CardLayout();
    private final JPanel rootCards = new JPanel(rootCardLayout);
    private final JPanel workspace = new JPanel(new BorderLayout());
    private final SidebarPanel sidebar;
    private final LoginPanel loginPanel;
    private final DashboardPanel dashboardPanel;
    private final PriorityPanel priorityPanel;
    private final TaskDetailPanel taskDetailPanel;
    private final FocusPanel focusPanel;
    private final TaskListPanel taskListPanel;
    private final StatisticsPanel statisticsPanel;
    private String currentPage = FOCUS;
    private String pageBeforeDetail = TASKS;

    public MainFrame(AppController appController) {
        super("Deadline Rescue V1.0");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        appController.setPersistenceErrorListener(exception ->
                JOptionPane.showMessageDialog(this,
                        "Task progress could not be saved: " + exception.getMessage(),
                        "Deadline Rescue", JOptionPane.ERROR_MESSAGE));
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                try {
                    taskDetailPanel.stopTracking();
                    appController.saveData();
                    System.exit(0);
                } catch (java.io.IOException exception) {
                    JOptionPane.showMessageDialog(MainFrame.this,
                            "Data could not be saved. The application will remain open.\n"
                                    + exception.getMessage(),
                            "Deadline Rescue", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
        setMinimumSize(new Dimension(990, 640));
        setSize(990, 640);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG_APP);
        setLayout(new BorderLayout());

        pages.setBackground(Theme.BG_APP);
        dashboardPanel = new DashboardPanel(appController, this::showTaskFilter);
        pages.add(dashboardPanel, DASHBOARD);
        taskDetailPanel = new TaskDetailPanel(appController, this::backFromTaskDetail);
        focusPanel = new FocusPanel(appController);
        priorityPanel = new PriorityPanel(appController, this::openTaskDetail, this::startFocusForTask);
        pages.add(priorityPanel, PRIORITY);
        pages.add(taskDetailPanel, TASK_DETAIL);
        pages.add(focusPanel, FOCUS);
        taskListPanel = new TaskListPanel(appController, this::openTaskDetail);
        pages.add(taskListPanel, TASKS);
        statisticsPanel = new StatisticsPanel(appController, this::openPriorityCenter, this::showTaskFilter);
        pages.add(statisticsPanel, STATISTICS);
        pages.add(createPlaceholder("SETTINGS", "Atur preferensi aplikasi."), SETTINGS);

        sidebar = new SidebarPanel(this::showSidebarPage, this::logout);
        workspace.add(sidebar, BorderLayout.WEST);
        workspace.add(pages, BorderLayout.CENTER);
        loginPanel = new LoginPanel(this::completeLogin);
        rootCards.add(loginPanel, LOGIN);
        rootCards.add(workspace, WORKSPACE);
        add(rootCards, BorderLayout.CENTER);
        showPage(DASHBOARD);
        rootCardLayout.show(rootCards, LOGIN);
    }

    private void completeLogin(String username) {
        int atIndex = username.indexOf('@');
        String displayName = atIndex > 0 ? username.substring(0, atIndex) : username;
        dashboardPanel.setUsername(displayName);
        rootCardLayout.show(rootCards, WORKSPACE);
    }

    private void showPage(String page) {
        currentPage = page;
        cardLayout.show(pages, page);
        if (DASHBOARD.equals(page)) {
            dashboardPanel.refreshDashboard();
        }
        if (FOCUS.equals(page)) {
            focusPanel.refreshTasks();
        }
        if (STATISTICS.equals(page)) {
            statisticsPanel.refresh();
        }
        String activeMenu = TASK_DETAIL.equals(page) ? TASKS : page;
        sidebar.setActivePage(activeMenu);
    }

    private void showTaskFilter(TaskListPanel.Filter filter) {
        taskListPanel.setFilter(filter);
        showPage(TASKS);
    }

    private void showSidebarPage(String page) {
        if (PRIORITY.equals(page)) {
            priorityPanel.clearPriorityFilter();
        }
        showPage(page);
    }

    private void openPriorityCenter(Task.Priority priority) {
        priorityPanel.setPriorityFilter(priority);
        showPage(PRIORITY);
    }

    /** Opens the Task Detail page for the given task (used by Priority Center and the task list). */
    public void openTaskDetail(Task task) {
        if (!TASK_DETAIL.equals(currentPage)) {
            pageBeforeDetail = currentPage;
        }
        taskDetailPanel.showTask(task);
        showPage(TASK_DETAIL);
    }

    private void startFocusForTask(Task task) {
        showPage(FOCUS);
        focusPanel.startFocusForTask(task);
    }

    /** Back button on Task Detail: returns to the page that opened it (Tasks, Priority Center, ...). */
    private void backFromTaskDetail() {
        showPage(pageBeforeDetail);
    }

    private JPanel createPlaceholder(String title, String subtitle) {
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(Theme.BG_APP);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.HEADER_BAR);
        header.setBorder(new EmptyBorder(17, 24, 17, 24));
        JLabel heading = new JLabel(title);
        heading.setFont(Theme.font(20, Font.BOLD));
        heading.setForeground(Theme.TEXT);
        header.add(heading, BorderLayout.WEST);
        page.add(header, BorderLayout.NORTH);

        JPanel content = new JPanel(new FlowLayout(FlowLayout.CENTER));
        content.setBackground(Theme.BG_APP);
        JLabel message = new JLabel(subtitle, SwingConstants.CENTER);
        message.setForeground(Theme.TEXT_MUTED);
        message.setFont(Theme.font(14, Font.PLAIN));
        content.add(message);
        page.add(content, BorderLayout.CENTER);
        return page;
    }

    private void logout() {
        dispose();
    }

    public static String pageForMenu(String menu) {
        switch (menu) {
            case "Dashboard":
                return DASHBOARD;
            case "Priority Center":
                return PRIORITY;
            case "Focus Mode":
                return FOCUS;
            case "Tasks":
                return TASKS;
            case "Statistics":
                return STATISTICS;
            case "Settings":
                return SETTINGS;
            default:
                throw new IllegalArgumentException("Unknown page: " + menu);
        }
    }
}
