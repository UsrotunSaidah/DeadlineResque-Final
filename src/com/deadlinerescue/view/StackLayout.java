package com.deadlinerescue.view;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager2;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Vertical stack: every child gets the full width and exactly its preferred height.
 * Children added with the constraint {@link #FILL} share any leftover height.
 * Unlike GridBagLayout it never squeezes children when the window is a little too narrow.
 */
public class StackLayout implements LayoutManager2 {
    public static final String FILL = "fill";

    private final int gap;
    private final Map<Component, Boolean> fillers = new IdentityHashMap<>();

    public StackLayout(int gap) {
        this.gap = gap;
    }

    @Override
    public void addLayoutComponent(Component component, Object constraints) {
        if (FILL.equals(constraints)) {
            fillers.put(component, Boolean.TRUE);
        }
    }

    @Override
    public void addLayoutComponent(String name, Component component) {
        addLayoutComponent(component, name);
    }

    @Override
    public void removeLayoutComponent(Component component) {
        fillers.remove(component);
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        return size(parent, false);
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return size(parent, true);
    }

    @Override
    public Dimension maximumLayoutSize(Container target) {
        return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    private Dimension size(Container parent, boolean minimum) {
        int width = 0;
        int height = 0;
        int visible = 0;
        for (Component child : parent.getComponents()) {
            if (!child.isVisible()) {
                continue;
            }
            Dimension pref = child.getPreferredSize();
            width = Math.max(width, minimum ? child.getMinimumSize().width : pref.width);
            height += pref.height;
            visible++;
        }
        if (visible > 1) {
            height += gap * (visible - 1);
        }
        Insets insets = parent.getInsets();
        return new Dimension(width + insets.left + insets.right, height + insets.top + insets.bottom);
    }

    @Override
    public void layoutContainer(Container parent) {
        Insets insets = parent.getInsets();
        int width = parent.getWidth() - insets.left - insets.right;
        int extra = parent.getHeight() - preferredLayoutSize(parent).height;
        int fillCount = 0;
        for (Component child : parent.getComponents()) {
            if (child.isVisible() && fillers.containsKey(child)) {
                fillCount++;
            }
        }
        int share = extra > 0 && fillCount > 0 ? extra / fillCount : 0;
        int y = insets.top;
        for (Component child : parent.getComponents()) {
            if (!child.isVisible()) {
                continue;
            }
            int height = child.getPreferredSize().height + (fillers.containsKey(child) ? share : 0);
            child.setBounds(insets.left, y, Math.max(0, width), height);
            y += height + gap;
        }
    }

    @Override
    public float getLayoutAlignmentX(Container target) {
        return 0.5f;
    }

    @Override
    public float getLayoutAlignmentY(Container target) {
        return 0.5f;
    }

    @Override
    public void invalidateLayout(Container target) {
        // nothing cached
    }
}
