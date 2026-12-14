package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.bengkel.inventory.desktop.ui.motion.Easing;
import com.bengkel.inventory.desktop.ui.motion.MotionPaint;
import com.bengkel.inventory.desktop.ui.motion.Tween;
import com.formdev.flatlaf.util.UIScale;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.RootPaneContainer;
import javax.swing.WindowConstants;

public final class ScrimDialog {
    private static final String STATE = ScrimDialog.class.getName();
    private static final KeyStroke ESCAPE = KeyStroke.getKeyStroke("ESCAPE");

    private ScrimDialog() { }

    public static void show(JDialog dialog) {
        RootPaneContainer owner = dialog.getOwner() instanceof RootPaneContainer root ? root : null;
        Component previousGlass = owner == null ? null : owner.getGlassPane();
        boolean glassVisible = previousGlass != null && previousGlass.isVisible();
        var state = new Transition();
        int originalClose = dialog.getDefaultCloseOperation();
        var closeListener = new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) { close(dialog); }
        };
        if (originalClose != WindowConstants.DO_NOTHING_ON_CLOSE) {
            dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            dialog.addWindowListener(closeListener);
            var keys = dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
            if (keys.get(ESCAPE) == null) {
                keys.put(ESCAPE, STATE);
                dialog.getRootPane().getActionMap().put(STATE, new AbstractAction() {
                    @Override public void actionPerformed(ActionEvent event) { close(dialog); }
                });
            }
        }

        dialog.getRootPane().putClientProperty(STATE, state);
        var defaultButton = dialog.getRootPane().getDefaultButton();
        state.panel.add(dialog.getContentPane(), BorderLayout.CENTER);
        dialog.setContentPane(state.panel);
        dialog.getRootPane().setDefaultButton(defaultButton);
        if (owner != null) {
            owner.setGlassPane(state.shade);
            state.shade.setVisible(true);
        }

        state.animateTo(1, () -> { });
        try {
            dialog.setVisible(true);
        } finally {
            state.cancel();
            dialog.removeWindowListener(closeListener);
            dialog.getRootPane().putClientProperty(STATE, null);
            if (owner != null && owner.getGlassPane() == state.shade) {
                owner.setGlassPane(previousGlass);
                previousGlass.setVisible(glassVisible);
            }
        }
    }

    public static boolean isClosing(JDialog dialog) {
        return dialog.getRootPane().getClientProperty(STATE) instanceof Transition state && state.closing;
    }

    public static void close(JDialog dialog) {
        close(dialog, () -> { });
    }

    public static void close(JDialog dialog, Runnable onClosed) {
        Runnable finish = () -> {
            dialog.dispose();
            onClosed.run();
        };
        if (dialog.getRootPane().getClientProperty(STATE) instanceof Transition state) {
            if (state.closing) return;
            state.closing = true;
            state.animateTo(0, finish);
        } else {
            finish.run();
        }
    }

    private static final class Transition {
        private double progress;
        private Animation animation;
        private boolean closing;
        private final JPanel shade = new JPanel() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setComposite(MotionPaint.alpha(progress));
                g.setColor(UiColors.DRAWER_DIMMER);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.dispose();
            }
        };
        private final RoundedPanel panel = new RoundedPanel(UiColors.BG_APP, UiMetrics.DIALOG_RADIUS) {
            @Override protected void paintChildren(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setComposite(MotionPaint.alpha(progress));
                g.translate(0, Math.round(UIScale.scale(UiSpacing.SM + UiSpacing.XS) * (1 - progress)));
                super.paintChildren(g);
                g.dispose();
            }
        };

        Transition() {
            panel.setShadow(false);
            panel.setOutline(null);
            panel.setLayout(new BorderLayout());
            shade.setOpaque(false);
        }

        void animateTo(double target, Runnable completed) {
            cancel();
            double from = progress;
            animation = AnimationManager.play(180, target == 1 ? Easing.EASE_OUT : Easing.EASE_IN,
                    value -> {
                        progress = Tween.lerp(from, target, value);
                        panel.repaint();
                        shade.repaint();
                    }, completed);
        }

        void cancel() {
            if (animation != null) animation.cancel();
        }
    }
}
