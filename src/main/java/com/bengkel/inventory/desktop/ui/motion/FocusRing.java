package com.bengkel.inventory.desktop.ui.motion;

import com.formdev.flatlaf.util.UIScale;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;
import javax.swing.JComponent;

public final class FocusRing extends FocusAdapter implements HierarchyListener {
    private final JComponent owner;
    private final Color color;
    private final int radius;
    private final boolean keyboardOnly;
    private final BasicStroke stroke = new BasicStroke(UIScale.scale(2f));
    private Animation motion;
    private double opacity;

    public FocusRing(JComponent owner, Color color, int radius, boolean keyboardOnly) {
        this.owner = owner;
        this.color = color;
        this.radius = radius;
        this.keyboardOnly = keyboardOnly;
        owner.addFocusListener(this);
        owner.addHierarchyListener(this);
    }

    @Override public void focusGained(FocusEvent event) {
        if (keyboardOnly && event.getCause() == FocusEvent.Cause.MOUSE_EVENT) return;
        stop();
        motion = AnimationManager.play(100, Easing.EASE_OUT, progress -> {
            opacity = progress;
            owner.repaint();
        }, () -> { });
    }

    @Override public void focusLost(FocusEvent event) { stop(); }

    @Override public void hierarchyChanged(HierarchyEvent event) {
        if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !owner.isShowing()) stop();
    }

    public void uninstall() {
        stop();
        owner.removeFocusListener(this);
        owner.removeHierarchyListener(this);
    }

    private void stop() {
        if (motion != null) motion.cancel();
        opacity = 0;
        owner.repaint();
    }

    public void paint(Graphics graphics) {
        if (opacity == 0 || !owner.hasFocus() || !owner.isEnabled()) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setComposite(MotionPaint.alpha(opacity));
        g.setColor(color);
        g.setStroke(stroke);
        int inset = UIScale.scale(2);
        int arc = Math.min(owner.getHeight() - 2 * inset, UIScale.scale(radius));
        g.drawRoundRect(inset, inset, owner.getWidth() - 2 * inset - 1, owner.getHeight() - 2 * inset - 1, arc, arc);
        g.dispose();
    }
}
