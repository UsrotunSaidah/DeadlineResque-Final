package com.deadlinerescue.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.border.EmptyBorder;

/** Hand-painted rounded button matching the Focus Mode style (used by Task Detail and Priority Center). */
public class ActionButton extends JButton {
    private final Color baseColor;
    private final Color textColor;
    private final boolean outline;

    public ActionButton(String text, Color background, Color foreground, boolean outline) {
        super(text);
        this.baseColor = background;
        this.textColor = foreground;
        this.outline = outline;
        setFont(Theme.font(12, Font.BOLD));
        setForeground(foreground);
        setBorder(new EmptyBorder(8, 14, 8, 14));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    public Dimension getPreferredSize() {
        if (isPreferredSizeSet()) {
            return super.getPreferredSize();
        }
        Dimension base = super.getPreferredSize();
        Icon icon = getIcon();
        int extra = icon == null ? 0 : icon.getIconWidth() + getIconTextGap();
        return new Dimension(Math.max(base.width, 70) + (getText().isEmpty() ? 0 : extra), 34);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        boolean enabled = isEnabled();
        Color fill = baseColor;
        if (!enabled) {
            fill = new Color(baseColor.getRed(), baseColor.getGreen(), baseColor.getBlue(), 95);
        } else if (getModel().isRollover()) {
            fill = baseColor.darker();
        }
        if (outline) {
            g.setColor(Theme.CARD);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g.setColor(textColor);
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 10, 10);
        } else {
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        }
        String text = getText();
        Icon icon = getIcon();
        g.setFont(getFont());
        int textWidth = text == null ? 0 : g.getFontMetrics().stringWidth(text);
        int iconWidth = icon == null ? 0 : icon.getIconWidth();
        int gap = iconWidth > 0 && textWidth > 0 ? getIconTextGap() : 0;
        int x = Math.max(6, (getWidth() - (iconWidth + gap + textWidth)) / 2);
        int centerY = getHeight() / 2;
        if (icon != null) {
            icon.paintIcon(this, g, x, centerY - icon.getIconHeight() / 2);
            x += iconWidth + gap;
        }
        if (textWidth > 0) {
            g.setColor(enabled ? textColor : Theme.TEXT_MUTED);
            g.drawString(text, x, centerY + (g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2);
        }
        g.dispose();
    }
}
