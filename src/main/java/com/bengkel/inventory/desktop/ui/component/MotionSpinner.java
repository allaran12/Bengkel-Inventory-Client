package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.formdev.flatlaf.util.UIScale;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Color;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import javax.swing.Icon;

public final class MotionSpinner implements Icon, HierarchyListener {
    private final Arc2D.Float arc = new Arc2D.Float();
    private final BasicStroke stroke = new BasicStroke(UIScale.scale(2f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private final Color color;
    private Component owner;
    private Animation motion;
    private double progress;

    public MotionSpinner() { this(UiColors.PRIMARY); }
    MotionSpinner(Color color) { this.color = color; }

    public void start(Component component) {
        stop();
        owner = component;
        owner.addHierarchyListener(this);
        if (owner.isShowing()) resume();
    }

    private void resume() {
        motion = AnimationManager.loop(900, value -> {
            progress = value;
            if (owner != null) owner.repaint();
        });
    }

    private void pause() {
        if (motion != null) {
            motion.cancel();
            motion = null;
        }
    }

    public void stop() {
        pause();
        if (owner != null) owner.removeHierarchyListener(this);
        owner = null;
    }

    @Override public void hierarchyChanged(HierarchyEvent event) {
        if (owner == null || (event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0) return;
        if (owner.isShowing() && motion == null) resume();
        else if (!owner.isShowing()) pause();
    }

    @Override public int getIconWidth() { return UIScale.scale(16); }
    @Override public int getIconHeight() { return getIconWidth(); }

    @Override public void paintIcon(Component owner, Graphics graphics, int x, int y) {
        Graphics2D copy = (Graphics2D) graphics.create();
        copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        copy.setColor(color);
        copy.setStroke(stroke);
        int inset = UIScale.scale(2);
        int size = getIconWidth() - 2 * inset;
        arc.setArc(x + inset, y + inset, size, size, -360 * progress, 250, Arc2D.OPEN);
        copy.draw(arc);
        copy.dispose();
    }
}
