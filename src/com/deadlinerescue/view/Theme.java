package com.deadlinerescue.view;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;

/** Shared colors and typography for the desktop interface. */
public final class Theme {
    public static final Color BG_APP = new Color(0xF5F1E6);
    public static final Color CARD = new Color(0xFAF8F0);
    public static final Color SIDEBAR = new Color(0xEDE6D3);
    public static final Color HEADER_BAR = new Color(0xEDE6D3);
    public static final Color SAGE = new Color(0x6B8F71);
    public static final Color SAGE_LIGHT = new Color(0x8FAE96);
    public static final Color TAN = new Color(0xD9CDB5);
    public static final Color TEXT = new Color(0x2B2B2B);
    public static final Color TEXT_MUTED = new Color(0x7A7466);
    public static final Color RED = new Color(0xC0504D);
    public static final Color WHITE = Color.WHITE;
    public static final Color SHADOW = new Color(0, 0, 0, 15);
    public static final Color SHADOW_SOFT_1 = new Color(0, 0, 0, 8);
    public static final Color SHADOW_SOFT_2 = new Color(0, 0, 0, 12);
    public static final Color SHADOW_SOFT_3 = new Color(0, 0, 0, 16);
    public static final Color SHADOW_SOFT_4 = new Color(0, 0, 0, 20);
    public static final Color NOTIF_OVERDUE_BG = new Color(0xE6EEF8);
    public static final Color NOTIF_OVERDUE_ICON = new Color(0xC0504D);
    public static final Color NOTIF_DEADLINE_BG = new Color(0xE6EEF8);
    public static final Color NOTIF_DEADLINE_ICON = new Color(0xE8A25A);
    public static final Color NOTIF_FOCUS_BG = new Color(0xE3EDE1);
    public static final Color NOTIF_FOCUS_ICON = new Color(0x8FAE96);
    public static final Color NOTIF_TASK_BG = new Color(0xE3EEF0);
    public static final Color NOTIF_TASK_ICON = new Color(0x9CC9E8);
    public static final Color NOTIF_COMPLETED_BG = new Color(0xE3EDE1);
    public static final Color NOTIF_COMPLETED_ICON = new Color(0x5FA86B);
    public static final Color NOTIF_UPCOMING_BG = new Color(0xFBF1D8);
    public static final Color NOTIF_UPCOMING_ICON = new Color(0xF0D77A);
    public static final Color NOTIF_UNREAD = new Color(0x4A80C4);
    public static final Color NOTIF_READ = new Color(0xA7A49B);
    public static final Color NOTIF_DEADLINE_LABEL = new Color(0xB97534);
    public static final Color NOTIF_FOCUS_LABEL = SAGE;
    public static final Color NOTIF_TASK_LABEL = new Color(0x4C829D);
    public static final Color NOTIF_COMPLETED_LABEL = new Color(0x4B8A55);
    public static final Color NOTIF_UPCOMING_LABEL = new Color(0x9B812B);
    private static final String FONT_FAMILY = resolveFontFamily();

    private Theme() {
    }

    public static Font font(int size, int style) {
        return new Font(FONT_FAMILY, style, size);
    }

    private static String resolveFontFamily() {
        String[] available = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        if (Arrays.asList(available).contains("Roboto")) {
            return "Roboto";
        }
        return Arrays.asList(available).contains("Segoe UI") ? "Segoe UI" : Font.SANS_SERIF;
    }
}
