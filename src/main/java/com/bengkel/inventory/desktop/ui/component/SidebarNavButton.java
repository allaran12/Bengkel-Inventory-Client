package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.formdev.flatlaf.util.UIScale;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusEvent;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.Timer;

public final class SidebarNavButton extends JToggleButton {
    private final Timer transition = new Timer(UiMetrics.ANIMATION_TICK, event -> updateHover());
    private float hover;
    private float start;
    private float target;
    private long startedAt;
    private boolean keyboardFocus;

    public SidebarNavButton(String label, String resource) {
        super(label);
        setHorizontalAlignment(SwingConstants.LEFT);
        setAlignmentX(LEFT_ALIGNMENT);
        setContentAreaFilled(false);
        setOpaque(false);
        setFocusPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        int padding = UIScale.scale(UiSpacing.SM);
        setBorder(BorderFactory.createEmptyBorder(0, padding, 0, padding));
        setIconTextGap(padding);
        setIcon(new NavIcon(resource, UiColors.SIDEBAR_ICON, UiColors.PRIMARY_DARK));
        setSelectedIcon(new NavIcon(resource, UiColors.SIDEBAR_ICON_ACTIVE, UiColors.ON_PRIMARY));
        int height = UIScale.scale(UiSpacing.NAVIGATION_ITEM_HEIGHT);
        setPreferredSize(new Dimension(super.getPreferredSize().width, height));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        addChangeListener(event -> updateModel());
        updateModel();
    }

    private void updateModel() {
        setForeground(isSelected() ? UiColors.ON_PRIMARY : UiColors.SIDEBAR_TEXT);
        setFont(isSelected() ? UiTypography.BUTTON_SMALL : UiTypography.SMALL);
        float requested = getModel().isRollover() ? 1 : 0;
        if (requested == target) return;
        target = requested;
        start = hover;
        startedAt = System.nanoTime();
        transition.restart();
    }

    private void updateHover() {
        float progress = Math.min(1, (System.nanoTime() - startedAt) / (UiMetrics.HOVER_MILLIS * 1_000_000f));
        hover = start + (target - start) * progress;
        repaint();
        if (progress >= 1) transition.stop();
    }

    @Override protected void processFocusEvent(FocusEvent event) {
        if (event.getID() == FocusEvent.FOCUS_GAINED) keyboardFocus = event.getCause() != FocusEvent.Cause.MOUSE_EVENT;
        super.processFocusEvent(event);
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int inset = UIScale.scale(UiMetrics.FOCUS_WIDTH);
        int arc = getHeight() - 2 * inset;
        if (isSelected() || hover > 0) {
            copy.setColor(isSelected() ? UiColors.SIDEBAR_ACTIVE
                    : UiColors.mix(UiColors.SIDEBAR_BG, UiColors.SIDEBAR_HOVER, hover));
            copy.fillRoundRect(inset, inset, getWidth() - 2 * inset, arc, arc, arc);
        }
        if (hasFocus() && keyboardFocus) {
            copy.setColor(UiColors.PRIMARY);
            copy.setStroke(new java.awt.BasicStroke(inset));
            copy.drawRoundRect(inset / 2, inset / 2, getWidth() - inset - 1,
                    getHeight() - inset - 1, getHeight(), getHeight());
        }
        copy.dispose();
        super.paintComponent(graphics);
    }

    @Override public void removeNotify() {
        transition.stop();
        super.removeNotify();
    }

    private static final class NavIcon implements Icon {
        private final int size = UIScale.scale(UiMetrics.ICON_BADGE_SIZE);
        private final FlatSVGIcon svg;
        private final Color background;

        private NavIcon(String resource, Color background, Color foreground) {
            this.background = background;
            svg = new FlatSVGIcon(resource, UiSpacing.SIDEBAR_ICON_SIZE, UiSpacing.SIDEBAR_ICON_SIZE)
                    .setColorFilter(new FlatSVGIcon.ColorFilter(ignored -> foreground));
        }

        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }
        @Override public void paintIcon(Component owner, Graphics graphics, int x, int y) {
            Graphics2D copy = (Graphics2D) graphics.create();
            copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            copy.setColor(background);
            copy.fillOval(x, y, size, size);
            svg.paintIcon(owner, copy, x + (size - svg.getIconWidth()) / 2,
                    y + (size - svg.getIconHeight()) / 2);
            copy.dispose();
        }
    }
}
