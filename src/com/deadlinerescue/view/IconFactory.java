package com.deadlinerescue.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.Icon;

/** Creates small, scalable vector-style interface icons without font glyphs. */
public final class IconFactory {
    public enum Type {
        DASHBOARD, PRIORITY, FOCUS, TASKS, STATISTICS, SETTINGS, LOGOUT, BELL, LIGHTBULB, CHECK, TRASH, DOT
    }

    private static final int SIZE = 20;

    private IconFactory() {
    }

    public static Icon icon(Type type, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component component, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.translate(x, y);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
                g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g.setColor(color);
                g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                draw(g, type);
                g.dispose();
            }

            @Override
            public int getIconWidth() {
                return SIZE;
            }

            @Override
            public int getIconHeight() {
                return SIZE;
            }
        };
    }

    private static void draw(Graphics2D g, Type type) {
        switch (type) {
            case DASHBOARD:
                g.drawRoundRect(2, 2, 6, 6, 1, 1);
                g.drawRoundRect(12, 2, 6, 6, 1, 1);
                g.drawRoundRect(2, 12, 6, 6, 1, 1);
                g.drawRoundRect(12, 12, 6, 6, 1, 1);
                break;
            case PRIORITY:
                Path2D priority = new Path2D.Double();
                priority.moveTo(10, 2);
                priority.lineTo(18, 17);
                priority.lineTo(2, 17);
                priority.closePath();
                g.draw(priority);
                g.drawLine(10, 7, 10, 12);
                g.fillOval(9, 14, 2, 2);
                break;
            case FOCUS:
                g.drawOval(2, 2, 16, 16);
                g.drawLine(10, 5, 10, 10);
                g.drawLine(10, 10, 14, 12);
                break;
            case TASKS:
                g.drawRoundRect(2, 2, 16, 16, 3, 3);
                g.drawLine(5, 10, 8, 13);
                g.drawLine(8, 13, 15, 6);
                break;
            case STATISTICS:
                g.drawLine(3, 18, 18, 18);
                g.fillRoundRect(4, 10, 3, 7, 1, 1);
                g.fillRoundRect(9, 6, 3, 11, 1, 1);
                g.fillRoundRect(14, 2, 3, 15, 1, 1);
                break;
            case SETTINGS:
                drawGear(g);
                break;
            case LOGOUT:
                g.drawRoundRect(2, 3, 10, 14, 2, 2);
                g.drawLine(8, 10, 18, 10);
                g.drawLine(14, 6, 18, 10);
                g.drawLine(14, 14, 18, 10);
                break;
            case BELL:
                Path2D bell = new Path2D.Double();
                bell.moveTo(4, 15);
                bell.curveTo(6, 13, 5, 8, 7, 5);
                bell.curveTo(9, 2, 13, 3, 14, 6);
                bell.curveTo(15, 9, 14, 13, 17, 15);
                bell.closePath();
                g.draw(bell);
                g.drawLine(3, 16, 18, 16);
                g.drawArc(8, 15, 5, 4, 180, 180);
                break;
            case LIGHTBULB:
                g.drawOval(4, 2, 12, 12);
                g.drawLine(7, 13, 7, 16);
                g.drawLine(13, 13, 13, 16);
                g.drawLine(7, 16, 13, 16);
                g.drawLine(8, 19, 12, 19);
                break;
            case CHECK:
                g.drawLine(3, 10, 8, 15);
                g.drawLine(8, 15, 18, 4);
                break;
            case TRASH:
                g.drawRoundRect(5, 6, 10, 12, 1, 1);
                g.drawLine(3, 4, 17, 4);
                g.drawLine(8, 2, 12, 2);
                g.drawLine(8, 9, 8, 15);
                g.drawLine(12, 9, 12, 15);
                break;
            case DOT:
                g.fillOval(7, 7, 6, 6);
                break;
            default:
                throw new IllegalArgumentException("Unsupported icon type: " + type);
        }
    }

    private static void drawGear(Graphics2D g) {
        g.drawOval(6, 6, 8, 8);
        for (int angle = 0; angle < 360; angle += 45) {
            double radians = Math.toRadians(angle);
            int x1 = (int) Math.round(10 + Math.cos(radians) * 6);
            int y1 = (int) Math.round(10 + Math.sin(radians) * 6);
            int x2 = (int) Math.round(10 + Math.cos(radians) * 9);
            int y2 = (int) Math.round(10 + Math.sin(radians) * 9);
            g.drawLine(x1, y1, x2, y2);
        }
    }
}
