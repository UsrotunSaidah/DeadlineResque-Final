package com.deadlinerescue.view;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** JPanel with a softly rounded background and subtle shadow. */
public class RoundedPanel extends JPanel {
    private final Color fillColor;
    private final int radius;
    private final boolean shadowEnabled;

    public RoundedPanel() {
        this(Theme.CARD, 14, true);
    }

    public RoundedPanel(Color fillColor, int radius) {
        this(fillColor, radius, true);
    }

    public RoundedPanel(Color fillColor, int radius, boolean shadowEnabled) {
        this.fillColor = fillColor;
        this.radius = radius;
        this.shadowEnabled = shadowEnabled;
        setOpaque(false);
        setBorder(shadowEnabled
                ? new EmptyBorder(6, 6, 6, 6)
                : new EmptyBorder(0, 0, 0, 0));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        int inset = shadowEnabled ? 6 : 0;
        int x = inset;
        int y = inset;
        int width = getWidth() - inset * 2;
        int height = getHeight() - inset * 2;
        if (shadowEnabled) {
            g.setColor(Theme.SHADOW_SOFT_1);
            g.fillRoundRect(x - 4, y - 4, width + 8, height + 8, radius + 8, radius + 8);
            g.setColor(Theme.SHADOW_SOFT_2);
            g.fillRoundRect(x - 3, y - 3, width + 6, height + 6, radius + 6, radius + 6);
            g.setColor(Theme.SHADOW_SOFT_3);
            g.fillRoundRect(x - 2, y - 2, width + 4, height + 4, radius + 4, radius + 4);
            g.setColor(Theme.SHADOW_SOFT_4);
            g.fillRoundRect(x - 1, y - 1, width + 2, height + 2, radius + 2, radius + 2);
        }
        g.setColor(fillColor);
        g.fillRoundRect(x, y, width, height, radius, radius);
        g.dispose();
    }
}
