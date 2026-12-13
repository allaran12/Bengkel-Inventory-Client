package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.util.UIScale;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JToggleButton;

public class SegmentedControl extends RoundedPanel {
    private final ButtonGroup group = new ButtonGroup();
    private final Map<String, JToggleButton> buttons = new LinkedHashMap<>();

    public SegmentedControl() {
        super(UiColors.BG_SURFACE, UiMetrics.PILL_RADIUS);
        int padding = UIScale.scale(UiSpacing.XS);
        setLayout(new FlowLayout(FlowLayout.LEFT, 0, 0));
        setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        setShadow(false);
    }

    public void addOption(String label, boolean selected, Runnable action) {
        JToggleButton button = new JToggleButton(label);
        button.setFont(UiTypography.BUTTON_SMALL);
        button.setMargin(new Insets(0, UiSpacing.SM, 0, UiSpacing.SM));
        button.putClientProperty(FlatClientProperties.STYLE, Map.of(
                "arc", UiMetrics.PILL_RADIUS, "minimumWidth", 0,
                "background", UiColors.BG_SURFACE, "foreground", UiColors.TEXT_SECONDARY,
                "borderColor", UiColors.TRANSPARENT, "hoverBackground", UiColors.SURFACE_HOVER,
                "selectedBackground", UiColors.PRIMARY_DARK, "selectedForeground", UiColors.ON_PRIMARY,
                "focusedBackground", UiColors.SURFACE_HOVER));
        Dimension preferred = button.getPreferredSize();
        button.setPreferredSize(new Dimension(preferred.width,
                UIScale.scale(UiSpacing.BUTTON_HEIGHT) - 2 * UIScale.scale(UiSpacing.XS)));
        group.add(button);
        buttons.put(label, button);
        add(button);
        button.setSelected(selected);
        button.addActionListener(event -> action.run());
    }

    public void select(String label) {
        JToggleButton button = buttons.get(label);
        if (button != null) button.setSelected(true);
    }
}
