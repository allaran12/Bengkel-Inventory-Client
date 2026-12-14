package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.Timer;

public class Toast extends RoundedPanel {

    public enum Type { SUCCESS, INFO, WARNING, ERROR }

    private final JLayeredPane layer;
    private final Timer timer;
    private final java.awt.event.ComponentAdapter repositionOnResize;

    private Toast(JLayeredPane layer, String message, Type type) {
        setLayout(new BorderLayout(UiSpacing.SM, 0));
        setShadow(false);
        this.layer = layer;
        java.awt.Color foreground = type == Type.SUCCESS ? UiColors.SUCCESS : type == Type.WARNING ? UiColors.LOW_STOCK
                : type == Type.ERROR ? UiColors.DANGER : UiColors.INFO;
        java.awt.Color background = type == Type.SUCCESS ? UiColors.SUCCESS_BG : type == Type.WARNING ? UiColors.LOW_STOCK_BG
                : type == Type.ERROR ? UiColors.DANGER_BG : UiColors.INFO_BG;
        setSurface(background);
        setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.MD, UiSpacing.SM, UiSpacing.SM));
        JLabel text = PlainText.label(message);
        text.setFont(UiTypography.BODY);
        text.setForeground(foreground);
        add(text, BorderLayout.CENTER);
        javax.swing.JButton close = new javax.swing.JButton("×");
        PillButton.small(close, "secondary");
        close.setToolTipText("Tutup notifikasi");
        close.getAccessibleContext().setAccessibleName("Tutup notifikasi");
        close.addActionListener(event -> dismiss());
        add(close, BorderLayout.EAST);
        setPreferredSize(new Dimension(380, 52));
        timer = new Timer(4000, event -> dismiss());
        timer.setRepeats(false);
        repositionOnResize = new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent event) { reposition(); }
        };
    }

    public static Toast show(JLayeredPane layer, String message, Type type) {
        Toast toast = new Toast(layer, message, type);
        layer.add(toast, JLayeredPane.POPUP_LAYER);
        toast.reposition();
        layer.addComponentListener(toast.repositionOnResize);
        if (type == Type.SUCCESS || type == Type.INFO) {
            toast.timer.start();
        }
        return toast;
    }

    private void reposition() {
        int width = Math.min(380, Math.max(240, layer.getWidth() - UiSpacing.LG * 2));
        setBounds(layer.getWidth() - width - UiSpacing.LG, UiSpacing.LG, width, 52);
        layer.repaint();
    }

    private void dismiss() {
        timer.stop();
        layer.removeComponentListener(repositionOnResize);
        layer.remove(this);
        layer.repaint();
    }
}
