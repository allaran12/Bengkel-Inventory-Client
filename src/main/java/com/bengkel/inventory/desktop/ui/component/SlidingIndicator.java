package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.bengkel.inventory.desktop.ui.motion.Easing;
import com.bengkel.inventory.desktop.ui.motion.Tween;
import com.formdev.flatlaf.util.UIScale;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.swing.JComponent;

public final class SlidingIndicator {
    private final JComponent owner;
    private final boolean sidebar;
    private final Rectangle position = new Rectangle();
    private final Rectangle dirty = new Rectangle();
    private Component selected;
    private Animation motion;
    private boolean moving;

    public SlidingIndicator(JComponent owner, boolean sidebar) {
        this.owner = owner;
        this.sidebar = sidebar;
    }

    public void select(Component next) {
        if (selected == next) return;
        if (motion != null) motion.cancel();
        Component old = selected;
        selected = next;
        if (old == null || !owner.isShowing() || old.getWidth() == 0 || next.getWidth() == 0) {
            moving = false;
            owner.repaint();
            return;
        }
        Rectangle from = moving ? new Rectangle(position) : old.getBounds();
        moving = true;
        motion = AnimationManager.play(sidebar ? 220 : 200, Easing.EASE_IN_OUT, progress -> {
            dirty.setBounds(position);
            position.setBounds(
                    (int) Math.round(Tween.lerp(from.x, next.getX(), progress)),
                    (int) Math.round(Tween.lerp(from.y, next.getY(), progress)),
                    (int) Math.round(Tween.lerp(from.width, next.getWidth(), progress)),
                    (int) Math.round(Tween.lerp(from.height, next.getHeight(), progress)));
            dirty.add(position);
            owner.repaint(dirty);
        }, () -> moving = false);
    }

    public void paint(Graphics2D graphics) {
        if (selected == null) return;
        int inset = UIScale.scale(sidebar ? 2 : 1);
        int x = (moving ? position.x : selected.getX()) + inset;
        int y = (moving ? position.y : selected.getY()) + inset;
        int width = (moving ? position.width : selected.getWidth()) - 2 * inset;
        int height = (moving ? position.height : selected.getHeight()) - 2 * inset;
        int arc = sidebar ? UIScale.scale(UiSpacing.SIDEBAR_ITEM_RADIUS) : height;
        graphics.setColor(UiColors.PRIMARY);
        graphics.fillRoundRect(x, y, width, height, arc, arc);
        if (sidebar) {
            int marker = UIScale.scale(UiSpacing.SIDEBAR_ACTIVE_INDICATOR_WIDTH);
            int padding = UIScale.scale(UiSpacing.SM);
            graphics.setColor(UiColors.ON_PRIMARY);
            graphics.fillRoundRect(x, y + padding, marker, height - 2 * padding, marker, marker);
        }
    }

    public void stop() {
        if (motion != null) motion.cancel();
        moving = false;
    }
}
