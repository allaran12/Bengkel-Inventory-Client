package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.bengkel.inventory.desktop.ui.motion.Easing;
import com.bengkel.inventory.desktop.ui.motion.Tween;
import com.formdev.flatlaf.util.UIScale;
import java.awt.BasicStroke;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import java.awt.event.HierarchyListener;
import javax.swing.AbstractButton;
import javax.swing.Icon;

final class SuccessMark implements Icon, HierarchyListener {
    private static final double FIRST_PART = .38;
    private final BasicStroke stroke = new BasicStroke(UIScale.scale(1.8f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private final AbstractButton button;
    private Animation motion;
    private double progress;

    SuccessMark(AbstractButton button) {
        this.button = button;
        button.addHierarchyListener(this);
    }

    void start() {
        motion = AnimationManager.play(250, Easing.EASE_OUT, value -> {
            progress = value;
            button.repaint();
        }, this::stop);
    }

    void stop() {
        if (motion != null) motion.cancel();
        button.removeHierarchyListener(this);
    }

    @Override public void hierarchyChanged(HierarchyEvent event) {
        if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !button.isShowing()) {
            progress = 1;
            stop();
        }
    }

    @Override public int getIconWidth() { return UIScale.scale(16); }
    @Override public int getIconHeight() { return getIconWidth(); }

    @Override public void paintIcon(Component owner, Graphics graphics, int x, int y) {
        if (progress == 0) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(stroke);
        g.setColor(UiColors.ON_PRIMARY);
        int startX = x + UIScale.scale(2), startY = y + UIScale.scale(8);
        int middleX = x + UIScale.scale(6), middleY = y + UIScale.scale(12);
        double first = Math.min(1, progress / FIRST_PART);
        g.drawLine(startX, startY, (int) Math.round(Tween.lerp(startX, middleX, first)),
                (int) Math.round(Tween.lerp(startY, middleY, first)));
        if (progress > FIRST_PART) {
            double second = (progress - FIRST_PART) / (1 - FIRST_PART);
            g.drawLine(middleX, middleY, (int) Math.round(Tween.lerp(middleX, x + UIScale.scale(14), second)),
                    (int) Math.round(Tween.lerp(middleY, y + UIScale.scale(4), second)));
        }
        g.dispose();
    }
}
