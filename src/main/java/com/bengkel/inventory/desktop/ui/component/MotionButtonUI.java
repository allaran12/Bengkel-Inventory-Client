package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.bengkel.inventory.desktop.ui.motion.Easing;
import com.bengkel.inventory.desktop.ui.motion.FocusRing;
import com.bengkel.inventory.desktop.ui.motion.Tween;
import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.ui.FlatButtonUI;
import com.formdev.flatlaf.ui.FlatUIUtils;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Rectangle;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;
import java.beans.PropertyChangeEvent;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.event.ChangeListener;
import javax.swing.plaf.ComponentUI;

public final class MotionButtonUI extends FlatButtonUI {
    private Color current;
    private Color target;
    private Animation motion;
    private FocusRing focus;
    private ChangeListener modelChanges;
    private HierarchyListener visibility;
    private boolean nativeFocus;
    private boolean ownsFocus;
    private boolean changingFocus;

    public static ComponentUI createUI(JComponent component) { return new MotionButtonUI(); }

    private MotionButtonUI() { super(false); }

    @Override protected void installListeners(AbstractButton button) {
        super.installListeners(button);
        nativeFocus = button.isFocusPainted();
        modelChanges = event -> updateColor(button, button.getModel().isArmed() && button.getModel().isPressed() ? 80 : 140);
        visibility = event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0) return;
            cancel();
            current = target = button.isShowing() ? resolveBackground(button) : null;
        };
        button.addChangeListener(modelChanges);
        button.addHierarchyListener(visibility);
    }

    @Override protected void uninstallListeners(AbstractButton button) {
        cancel();
        button.removeChangeListener(modelChanges);
        button.removeHierarchyListener(visibility);
        if (focus != null) focus.uninstall();
        super.uninstallListeners(button);
        if (ownsFocus) button.setFocusPainted(nativeFocus);
    }

    @Override protected void propertyChange(AbstractButton button, PropertyChangeEvent event) {
        super.propertyChange(button, event);
        switch (event.getPropertyName()) {
            case FlatClientProperties.STYLE -> {
                if (PillButton.usesAnimatedFocus(button) && nativeFocus && focus == null) {
                    changingFocus = true;
                    button.setFocusPainted(false);
                    changingFocus = false;
                    ownsFocus = true;
                    focus = new FocusRing(button, UiColors.PRIMARY, PillButton.isPill(button) ? UiMetrics.PILL_RADIUS : UiMetrics.FORM_RADIUS, false);
                }
                updateColor(button, PillButton.isSuccess(button) ? 250 : 140);
            }
            case "focusPainted" -> {
                if (!changingFocus) nativeFocus = button.isFocusPainted();
            }
            default -> { }
        }
    }

    private void updateColor(AbstractButton button, int duration) {
        Color next = resolveBackground(button);
        if (next == null || !button.isShowing()) {
            cancel();
            current = target = next;
            return;
        }
        if (next.equals(target)) return;
        Color start = current;
        cancel();
        target = next;
        if (start == null || next.equals(start)) {
            current = next;
            return;
        }
        Color[] colors = Tween.palette(start, next);
        motion = AnimationManager.play(duration, Easing.EASE_OUT, progress -> {
            current = Tween.color(colors, progress);
            button.repaint();
        }, () -> { });
    }

    private Color resolveBackground(AbstractButton button) {
        Color color = super.getBackground(button);
        return color == null ? null : FlatUIUtils.deriveColor(color, getBackgroundBase(button, isDefaultButton(button)));
    }

    private static boolean isDefaultButton(AbstractButton button) {
        return button instanceof javax.swing.JButton push && push.isDefaultButton();
    }

    private void cancel() {
        if (motion != null) motion.cancel();
    }

    @Override protected Color getBackground(JComponent component) {
        return current != null && component.isShowing() ? current : super.getBackground(component);
    }

    @Override protected void paintText(Graphics graphics, AbstractButton button, Rectangle bounds, String text) {
        super.paintText(graphics, button, bounds, text);
        if (PillButton.isRemove(button) && button.getModel().isRollover()) {
            graphics.setColor(UiColors.DANGER);
            int baseline = bounds.y + graphics.getFontMetrics().getAscent() + 1;
            graphics.drawLine(bounds.x, baseline, bounds.x + bounds.width, baseline);
        }
    }

    @Override public void paint(Graphics graphics, JComponent component) {
        super.paint(graphics, component);
        if (focus != null) focus.paint(graphics);
    }
}
