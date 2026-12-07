package com.deadlinerescue.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Sidebar navigation shared by all pages in the main window. */
public class SidebarPanel extends JPanel {
    private static final String[][] MENU_ITEMS = {
        {"Dashboard", "DASHBOARD"},
        {"Priority Center", "PRIORITY"},
        {"Focus Mode", "FOCUS"},
        {"Tasks", "TASKS"},
        {"Statistics", "STATISTICS"}
    };

    private final Map<String, SidebarButton> menuButtons = new LinkedHashMap<>();

    public SidebarPanel(Consumer<String> pageListener, Runnable logoutAction) {
        setLayout(new BorderLayout());
        setPreferredSize(new Dimension(205, 0));
        setBackground(Theme.SIDEBAR);

        JPanel brand = new JPanel(new BorderLayout());
        brand.setBackground(Theme.SAGE_LIGHT);
        brand.setPreferredSize(new Dimension(205, 60));
        brand.setBorder(new EmptyBorder(0, 18, 0, 12));
        JLabel title = new JLabel("DEADLINE RESCUE");
        title.setFont(Theme.font(15, Font.BOLD));
        title.setForeground(Theme.WHITE);
        brand.add(title, BorderLayout.CENTER);
        add(brand, BorderLayout.NORTH);

        JPanel menu = new JPanel();
        menu.setOpaque(false);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(new EmptyBorder(16, 0, 12, 0));
        for (String[] item : MENU_ITEMS) {
            String label = item[0];
            SidebarButton button = new SidebarButton(label,
                    IconFactory.Type.valueOf(item[1]));
            button.setAlignmentX(Component.CENTER_ALIGNMENT);
            button.addActionListener(event -> pageListener.accept(MainFrame.pageForMenu(label)));
            menuButtons.put(label, button);
            menu.add(button);
            menu.add(Box.createVerticalStrut(2));
        }
        add(menu, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(0, 8));
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(8, 0, 12, 0));
        JPanel separator = new JPanel();
        separator.setPreferredSize(new Dimension(0, 1));
        separator.setBackground(Theme.TAN);
        separator.setBorder(BorderFactory.createEmptyBorder());
        footer.add(separator, BorderLayout.NORTH);
        SidebarButton logout = new SidebarButton("Log Out", IconFactory.Type.LOGOUT);
        logout.addActionListener(event -> logoutAction.run());
        footer.add(logout, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    public void setActivePage(String page) {
        for (Map.Entry<String, SidebarButton> entry : menuButtons.entrySet()) {
            entry.getValue().setActive(MainFrame.pageForMenu(entry.getKey()).equals(page));
        }
    }
}
