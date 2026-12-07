package com.deadlinerescue.view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;

/** Reusable, custom-painted navigation button for the application sidebar. */
public final class SidebarButton extends JButton {
    private final String label;
    private final IconFactory.Type iconType;
    private boolean active;

    public SidebarButton(String label, IconFactory.Type iconType) {
        super(label);
        this.label = label;
        this.iconType = iconType;
        setFont(Theme.font(14, Font.PLAIN));
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(189, 48));
        setMinimumSize(new Dimension(0, 48));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        getAccessibleContext().setAccessibleName(label);
    }

    public void setActive(boolean active) {
        this.active = active;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        if (active) {
            g.setColor(Theme.SAGE_LIGHT);
            g.fillRoundRect(8, 1, getWidth() - 16, getHeight() - 2, 10, 10);
        } else if (getModel().isRollover()) {
            g.setColor(Theme.SIDEBAR.darker());
            g.fillRoundRect(8, 1, getWidth() - 16, getHeight() - 2, 10, 10);
        }

        Color foreground = active ? Theme.WHITE : Theme.TEXT;
        IconFactory.icon(iconType, foreground).paintIcon(this, g, 20, 14);
        g.setColor(foreground);
        g.setFont(Theme.font(14, Font.PLAIN));
        int textX = 52;
        if (active) {
            g.setFont(Theme.font(14, Font.BOLD));
            g.drawString(label, textX, 21);
            g.setFont(Theme.font(11, Font.PLAIN));
            g.drawString("Active", textX, 38);
        } else {
            int baseline = (getHeight() + g.getFontMetrics().getAscent()
                    - g.getFontMetrics().getDescent()) / 2;
            g.drawString(label, textX, baseline);
        }
        g.dispose();
    }
}
