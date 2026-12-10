package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class EmptyStatePanel extends JPanel {

    public EmptyStatePanel(String title, String description, String actionLabel, Runnable action) {
        super(new BorderLayout());
        setOpaque(false);
        JPanel content = new JPanel(new java.awt.GridLayout(0, 1, 0, UiSpacing.SM));
        content.setOpaque(false);
        JLabel heading = new JLabel(title, JLabel.CENTER);
        heading.setFont(UiTypography.SECTION_TITLE);
        heading.setForeground(UiColors.TEXT_PRIMARY);
        JLabel detail = new JLabel(description, JLabel.CENTER);
        detail.setFont(UiTypography.BODY);
        detail.setForeground(UiColors.TEXT_SECONDARY);
        content.add(heading);
        content.add(detail);
        if (actionLabel != null && !actionLabel.isBlank()) {
            JButton button = new JButton(actionLabel);
            button.addActionListener(event -> {
                if (action != null) {
                    action.run();
                }
            });
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER));
            actions.setOpaque(false);
            actions.add(button);
            content.add(actions);
        }
        JPanel centered = new JPanel(new BorderLayout());
        centered.setOpaque(false);
        centered.setBorder(BorderFactory.createEmptyBorder(UiSpacing.XL, UiSpacing.LG, UiSpacing.XL, UiSpacing.LG));
        centered.add(content, BorderLayout.CENTER);
        add(centered, BorderLayout.CENTER);
    }
}
