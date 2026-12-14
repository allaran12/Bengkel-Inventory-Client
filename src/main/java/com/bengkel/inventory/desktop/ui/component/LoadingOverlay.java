package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class LoadingOverlay extends JPanel {

    public LoadingOverlay(String message) {
        super(new FlowLayout(FlowLayout.CENTER, UiSpacing.MD, UiSpacing.LG));
        setOpaque(false);
        JLabel label = new JLabel(message);
        label.setFont(UiTypography.BODY);
        label.setForeground(UiColors.TEXT_SECONDARY);
        var spinner = new MotionSpinner();
        JLabel progress = new JLabel(spinner);
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) spinner.start(progress);
                else spinner.stop();
            }
        });
        RoundedPanel content = new RoundedPanel();
        content.setShadow(false);
        content.setLayout(new BorderLayout(UiSpacing.MD, 0));
        content.setBorder(BorderFactory.createEmptyBorder(UiSpacing.SM, UiSpacing.MD, UiSpacing.SM, UiSpacing.MD));
        content.add(progress, BorderLayout.WEST);
        content.add(label, BorderLayout.CENTER);
        add(content);
    }
}
