package com.deadlinerescue.view;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.JTextArea;

/** Read-only wrapping text with a predictable preferred height for a given width (plain-text, no HTML). */
final class WrappedText extends JTextArea {
    private final int width;

    WrappedText(String text, Font font, Color color, int width) {
        super(text);
        this.width = width;
        setEditable(false);
        setFocusable(false);
        setLineWrap(true);
        setWrapStyleWord(true);
        setOpaque(false);
        setBorder(null);
        setFont(font);
        setForeground(color);
    }

    @Override
    public Dimension getPreferredSize() {
        setSize(width, Short.MAX_VALUE);
        Dimension d = super.getPreferredSize();
        return new Dimension(width, d.height);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(Math.min(width, 120), getPreferredSize().height);
    }
}
