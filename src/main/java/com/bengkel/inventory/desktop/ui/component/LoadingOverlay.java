package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;

public class LoadingOverlay extends JPanel {

    public LoadingOverlay(String message) {
        super(new FlowLayout(FlowLayout.CENTER, UiSpacing.MD, UiSpacing.LG));
        setOpaque(false);
        JLabel label = new JLabel(message);
        label.setFont(UiTypography.BODY);
        label.setForeground(UiColors.TEXT_SECONDARY);
        JProgressBar progress = new JProgressBar();
        progress.setIndeterminate(true);
        progress.setPreferredSize(new java.awt.Dimension(120, 12));
        JPanel content = new JPanel(new BorderLayout(UiSpacing.MD, 0));
        content.setBackground(UiColors.BG_SURFACE);
        content.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiColors.BORDER),
                BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.MD, UiSpacing.SM, UiSpacing.MD)));
        content.add(progress, BorderLayout.WEST);
        content.add(label, BorderLayout.CENTER);
        add(content);
    }
}
