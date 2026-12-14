package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import com.formdev.flatlaf.util.UIScale;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusEvent;
import javax.swing.BorderFactory;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.bengkel.inventory.desktop.ui.motion.Easing;
import com.bengkel.inventory.desktop.ui.motion.Tween;

public final class SidebarNavButton extends JToggleButton {
    private static final Color[] HOVER_COLORS = Tween.palette(UiColors.SIDEBAR_BG, UiColors.SIDEBAR_HOVER);
    private Animation transition;
    private double hover;
    private double target;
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
        setIcon(navIcon(resource, UiColors.SIDEBAR_TEXT));
        setSelectedIcon(navIcon(resource, UiColors.ON_PRIMARY));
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
        if (transition != null) transition.cancel();
        double start = hover;
        transition = AnimationManager.play(UiMetrics.HOVER_MILLIS, Easing.EASE_OUT, progress -> {
            hover = Tween.lerp(start, requested, progress);
            repaint();
        }, () -> { });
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
        int height = getHeight() - 2 * inset;
        int arc = UIScale.scale(UiSpacing.SIDEBAR_ITEM_RADIUS);
        if (isSelected() || hover > 0) {
            copy.setColor(isSelected() ? UiColors.SIDEBAR_ACTIVE
                    : Tween.color(HOVER_COLORS, hover));
            copy.fillRoundRect(inset, inset, getWidth() - 2 * inset, height, arc, arc);
        }
        if (isSelected()) {
            copy.setColor(UiColors.ON_PRIMARY);
            int marker = UIScale.scale(UiSpacing.SIDEBAR_ACTIVE_INDICATOR_WIDTH);
            copy.fillRoundRect(inset, UIScale.scale(UiSpacing.SM), marker,
                    getHeight() - 2 * UIScale.scale(UiSpacing.SM), marker, marker);
        }
        if (hasFocus() && keyboardFocus) {
            copy.setColor(UiColors.SIDEBAR_TEXT);
            copy.setStroke(new java.awt.BasicStroke(inset));
            copy.drawRoundRect(inset / 2, inset / 2, getWidth() - inset - 1,
                    getHeight() - inset - 1, arc, arc);
        }
        copy.dispose();
        super.paintComponent(graphics);
    }

    @Override public void removeNotify() {
        if (transition != null) transition.cancel();
        super.removeNotify();
    }

    private static FlatSVGIcon navIcon(String resource, Color foreground) {
        return new FlatSVGIcon(resource, UiSpacing.SIDEBAR_ICON_SIZE, UiSpacing.SIDEBAR_ICON_SIZE)
                .setColorFilter(new FlatSVGIcon.ColorFilter(ignored -> foreground));
    }
}
