package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.bengkel.inventory.desktop.ui.motion.Easing;
import com.formdev.flatlaf.util.UIScale;
import com.bengkel.inventory.desktop.ui.motion.MotionPaint;
import java.awt.Component;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JTextArea;
import javax.swing.Timer;

public final class Toast extends RoundedPanel {
    public enum Type { SUCCESS, INFO, WARNING, ERROR }

    private static final String ACTIVE_TOAST = Toast.class.getName();
    private final JLayeredPane layer;
    private final Timer timer;
    private final Component footer;
    private final JButton close = new JButton("×");
    private int restingY;
    private final JTextArea text = new JTextArea();
    private final ComponentAdapter repositionOnResize = new ComponentAdapter() {
        @Override public void componentResized(ComponentEvent event) { reposition(); }
    };
    private Animation motion;
    private float opacity;
    private boolean dismissing;

    private Toast(JLayeredPane layer, String message, Type type, Component footer) {
        super(switch (type) {
            case SUCCESS -> UiColors.SUCCESS;
            case ERROR -> UiColors.DANGER;
            case INFO -> UiColors.INFO_BG;
            case WARNING -> UiColors.LOW_STOCK_BG;
        }, UiSpacing.SM);
        this.layer = layer;
        this.footer = footer;
        setLayout(new BorderLayout(UIScale.scale(UiSpacing.SM), 0));
        setShadow(false);
        setOutline(null);
        Color foreground = switch (type) {
            case SUCCESS, ERROR -> UiColors.ON_PRIMARY;
            case WARNING -> UiColors.LOW_STOCK;
            case INFO -> UiColors.INFO;
        };
        int padding = UIScale.scale(UiSpacing.SM);
        setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        text.setText(message);
        text.setOpaque(false);
        text.setFocusable(false);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(UiTypography.BODY);
        text.setForeground(foreground);
        add(text, BorderLayout.CENTER);
        if (type == Type.SUCCESS) {
            JLabel check = new JLabel("✓");
            check.setFont(UiTypography.BUTTON_SMALL);
            check.setForeground(foreground);
            add(check, BorderLayout.WEST);
        }
        PillButton.small(close, "secondary");
        close.setToolTipText("Tutup notifikasi");
        close.getAccessibleContext().setAccessibleName("Tutup notifikasi");
        close.addActionListener(event -> dismiss());
        add(close, BorderLayout.EAST);
        timer = new Timer(4000, event -> dismiss());
        timer.setRepeats(false);
    }

    public static Toast show(JLayeredPane layer, String message, Type type) {
        return show(layer, message, type, null);
    }

    public static Toast show(JLayeredPane layer, String message, Type type, Component footer) {
        if (layer.getClientProperty(ACTIVE_TOAST) instanceof Toast old) old.removeToast();
        Toast toast = new Toast(layer, message, type, footer);
        layer.putClientProperty(ACTIVE_TOAST, toast);
        layer.add(toast, JLayeredPane.DRAG_LAYER);
        layer.addComponentListener(toast.repositionOnResize);
        toast.reposition();
        toast.motion = AnimationManager.play(200, Easing.EASE_OUT, toast::showProgress, () -> { });
        toast.timer.start();
        return toast;
    }

    private void reposition() {
        int margin = UIScale.scale(UiSpacing.LG);
        int width = Math.max(1, Math.min(UIScale.scale(460), layer.getWidth() - 2 * margin));
        text.setSize(Math.max(1, width - UIScale.scale(82)), Short.MAX_VALUE);
        int height = Math.max(UIScale.scale(48), getPreferredSize().height);
        int bottom = layer.getHeight();
        if (footer != null && footer.isShowing()) {
            bottom = Math.min(bottom, SwingUtilities.convertPoint(footer, 0, 0, layer).y);
        }
        restingY = Math.max(0, bottom - height - margin);
        int offset = Math.round(UIScale.scale(UiSpacing.MD) * (1 - opacity));
        setBounds(Math.max(0, layer.getWidth() - width - margin), restingY + offset, width, height);
    }

    private void showProgress(double value) {
        opacity = (float) value;
        int y = restingY + Math.round(UIScale.scale(UiSpacing.MD) * (1 - opacity));
        setLocation(getX(), Math.max(0, y));
        repaint();
    }

    @Override public void paint(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        copy.setComposite(MotionPaint.alpha(opacity));
        super.paint(copy);
        copy.dispose();
    }

    @Override public boolean contains(int x, int y) {
        return close.getBounds().contains(x, y);
    }

    private void dismiss() {
        if (dismissing) return;
        dismissing = true;
        timer.stop();
        if (motion != null) motion.cancel();
        float start = opacity;
        motion = AnimationManager.play(160, Easing.EASE_IN, progress -> showProgress(start * (1 - progress)),
                this::removeToast);
    }

    private void removeToast() {
        timer.stop();
        if (motion != null) motion.cancel();
        layer.removeComponentListener(repositionOnResize);
        if (layer.getClientProperty(ACTIVE_TOAST) == this) layer.putClientProperty(ACTIVE_TOAST, null);
        layer.remove(this);
        layer.repaint(getBounds());
    }

    @Override public void removeNotify() {
        timer.stop();
        if (motion != null) motion.cancel();
        layer.removeComponentListener(repositionOnResize);
        if (layer.getClientProperty(ACTIVE_TOAST) == this) layer.putClientProperty(ACTIVE_TOAST, null);
        super.removeNotify();
    }
}
