package com.deadlinerescue.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Component;
import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JPanel;

/** Small layout helpers shared by the Task Detail and Priority Center pages. */
final class LayoutUtil {
    private LayoutUtil() {
    }

    /** Wraps a component so its preferred width is fixed while its height still follows the content. */
    static JPanel fixedWidth(JComponent component, int width) {
        JPanel holder = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(width, component.getPreferredSize().height);
            }

            @Override
            public Dimension getMinimumSize() {
                return new Dimension(width, component.getMinimumSize().height);
            }
        };
        holder.setOpaque(false);
        holder.add(component, BorderLayout.CENTER);
        return holder;
    }

    static Component gap(int height) {
        return Box.createRigidArea(new Dimension(0, height));
    }
}
