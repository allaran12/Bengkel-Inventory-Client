package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class ErrorStatePanel extends JPanel {

    public ErrorStatePanel(String reason, Runnable retry) {
        super(new BorderLayout(UiSpacing.MD, UiSpacing.MD));
        setOpaque(false);
        JLabel message = new JLabel("Data gagal dimuat. " + (reason == null ? "Periksa koneksi lalu coba lagi." : reason));
        message.setForeground(UiColors.DANGER);
        message.setFont(UiTypography.BODY);
        add(message, BorderLayout.CENTER);
        JButton retryButton = new JButton("Coba Lagi");
        retryButton.addActionListener(event -> {
            if (retry != null) {
                retry.run();
            }
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        actions.add(retryButton);
        add(actions, BorderLayout.SOUTH);
    }
}
