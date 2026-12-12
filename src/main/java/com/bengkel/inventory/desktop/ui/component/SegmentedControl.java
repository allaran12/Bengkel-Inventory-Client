package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import java.awt.FlowLayout;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

public class SegmentedControl extends JPanel {
    private final ButtonGroup group = new ButtonGroup();
    private final Map<String, JToggleButton> buttons = new LinkedHashMap<>();

    public SegmentedControl() {
        super(new FlowLayout(FlowLayout.LEFT, UiSpacing.SM, 0));
        setOpaque(false);
    }

    public void addOption(String label, boolean selected, Runnable action) {
        JToggleButton button = new JToggleButton(label);
        button.setFont(UiTypography.SMALL);
        button.setFocusPainted(false);
        button.putClientProperty("JButton.buttonType", "roundRect");
        button.putClientProperty("JButton.arc", UiSpacing.TOPBAR_PROFILE_CHIP_RADIUS);
        button.setMargin(new java.awt.Insets(UiSpacing.XS, UiSpacing.MD, UiSpacing.XS, UiSpacing.MD));
        button.addChangeListener(event -> style(button));
        group.add(button);
        buttons.put(label, button);
        add(button);
        button.setSelected(selected);
        style(button);
        button.addActionListener(event -> action.run());
    }

    public void select(String label) {
        JToggleButton button = buttons.get(label);
        if (button != null) button.setSelected(true);
    }

    private static void style(JToggleButton button) {
        button.setBackground(button.isSelected() ? UiColors.PRIMARY : UiColors.BG_SURFACE);
        button.setForeground(button.isSelected() ? UiColors.ON_PRIMARY : UiColors.TEXT_SECONDARY);
        button.setContentAreaFilled(true);
    }
}
