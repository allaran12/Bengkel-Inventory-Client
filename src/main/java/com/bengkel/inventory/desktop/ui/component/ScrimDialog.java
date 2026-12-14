package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.bengkel.inventory.desktop.ui.motion.Easing;
import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.RootPaneContainer;

public final class ScrimDialog {
    private ScrimDialog() { }

    public static void show(JDialog dialog) {
        if (!(dialog.getOwner() instanceof RootPaneContainer owner)) {
            dialog.setVisible(true);
            return;
        }
        var previous = owner.getGlassPane();
        boolean wasVisible = previous.isVisible();
        var shade = new Shade();
        owner.setGlassPane(shade);
        shade.setVisible(true);
        Animation enter = AnimationManager.play(180, Easing.EASE_OUT, shade::setAlpha, () -> { });
        try {
            dialog.setVisible(true);
        } finally {
            enter.cancel();
            owner.setGlassPane(previous);
            previous.setVisible(wasVisible);
        }
    }

    private static final class Shade extends JPanel {
        private float alpha;

        Shade() { setOpaque(false); }

        void setAlpha(double value) {
            alpha = (float) value;
            repaint();
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D copy = (Graphics2D) graphics.create();
            copy.setComposite(AlphaComposite.SrcOver.derive(alpha));
            copy.setColor(UiColors.DRAWER_DIMMER);
            copy.fillRect(0, 0, getWidth(), getHeight());
            copy.dispose();
        }
    }
}
