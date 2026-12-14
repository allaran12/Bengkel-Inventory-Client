package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.formdev.flatlaf.util.UIScale;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import javax.swing.Icon;

public final class MotionSpinner implements Icon {
    private final Arc2D.Float arc = new Arc2D.Float();
    private final BasicStroke stroke = new BasicStroke(UIScale.scale(2f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private Animation motion;
    private double progress;

    public void start(Component owner) {
        stop();
        motion = AnimationManager.loop(900, value -> {
            progress = value;
            if (owner.isShowing()) owner.repaint();
        });
    }

    public void stop() {
        if (motion != null) motion.cancel();
    }

    @Override public int getIconWidth() { return UIScale.scale(16); }
    @Override public int getIconHeight() { return getIconWidth(); }

    @Override public void paintIcon(Component owner, Graphics graphics, int x, int y) {
        Graphics2D copy = (Graphics2D) graphics.create();
        copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        copy.setColor(UiColors.PRIMARY);
        copy.setStroke(stroke);
        int inset = UIScale.scale(2);
        int size = getIconWidth() - 2 * inset;
        arc.setArc(x + inset, y + inset, size, size, -360 * progress, 250, Arc2D.OPEN);
        copy.draw(arc);
        copy.dispose();
    }
}
