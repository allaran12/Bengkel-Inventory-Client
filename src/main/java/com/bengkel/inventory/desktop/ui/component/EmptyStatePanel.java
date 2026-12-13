package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.formdev.flatlaf.util.UIScale;
import com.bengkel.inventory.desktop.config.UiTypography;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class EmptyStatePanel extends JPanel {

    public EmptyStatePanel(String title, String description, String actionLabel, Runnable action) {
        super(new java.awt.GridBagLayout());
        setOpaque(false);
        JPanel content = new JPanel(new java.awt.GridBagLayout());
        content.setOpaque(false);
        java.awt.GridBagConstraints constraints = new java.awt.GridBagConstraints();
        constraints.gridx = 0; constraints.gridy = 0; constraints.insets = new java.awt.Insets(0, 0, UIScale.scale(UiSpacing.SM), 0);
        content.add(new IconBadge("com/bengkel/inventory/desktop/icons/products.svg",
                UiSpacing.ICON_SIZE, UiSpacing.EMPTY_ICON_SIZE, UiSpacing.EMPTY_ICON_SIZE,
                UiColors.PRIMARY_SOFT, UiColors.PRIMARY), constraints);
        constraints.gridy++;
        JLabel heading = new JLabel(title, JLabel.CENTER);
        heading.setFont(UiTypography.SECTION_TITLE);
        heading.setForeground(UiColors.TEXT_PRIMARY);
        JLabel detail = new JLabel(description, JLabel.CENTER);
        detail.setFont(UiTypography.BODY);
        detail.setForeground(UiColors.TEXT_SECONDARY);
        content.add(heading, constraints);
        constraints.gridy++; constraints.insets = new java.awt.Insets(0, 0, UIScale.scale(UiSpacing.SM), 0);
        content.add(detail, constraints);
        if (actionLabel != null && !actionLabel.isBlank()) {
            JButton button = new JButton(actionLabel);
            PillButton.style(button, "primary");
            button.addActionListener(event -> {
                if (action != null) {
                    action.run();
                }
            });
            constraints.gridy++;
            JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER));
            actions.setOpaque(false);
            actions.add(button);
            content.add(actions, constraints);
        }
        add(content);
    }
}
