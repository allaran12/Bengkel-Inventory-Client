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
import javax.swing.ButtonGroup;
import javax.swing.JToggleButton;

public class SegmentedControl extends RoundedPanel {
    private final SlidingIndicator selection = new SlidingIndicator(this, false);
    private final ButtonGroup group = new ButtonGroup();
    private final Map<String, JToggleButton> buttons = new LinkedHashMap<>();

    public SegmentedControl() {
        super(UiColors.TRANSPARENT, UiMetrics.PILL_RADIUS);
        setLayout(new FlowLayout(FlowLayout.LEFT, UIScale.scale(UiSpacing.XS), 0));
        setOutline(null);
        setShadow(false);
    }

    public void addOption(String label, boolean selected, Runnable action) {
        JToggleButton button = new JToggleButton(label);
        button.setFont(UiTypography.BUTTON_SMALL);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.addItemListener(event -> {
            if (button.isSelected()) selection.select(button);
            button.setForeground(button.isSelected() ? UiColors.ON_PRIMARY : UiColors.TEXT_SECONDARY);
        });
        button.getModel().addChangeListener(event -> repaint(button.getBounds()));
        button.setMargin(new Insets(0, UiSpacing.SM, 0, UiSpacing.SM));
        button.putClientProperty(FlatClientProperties.STYLE, Map.of(
                "arc", UiMetrics.PILL_RADIUS, "minimumWidth", 0,
                "background", UiColors.BG_SURFACE, "foreground", UiColors.TEXT_SECONDARY,
                "borderColor", UiColors.TRANSPARENT, "hoverBackground", UiColors.SURFACE_HOVER,
                "selectedBackground", UiColors.PRIMARY, "selectedForeground", UiColors.ON_PRIMARY,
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

    @Override protected void paintComponent(java.awt.Graphics graphics) {
        super.paintComponent(graphics);
        var copy = (java.awt.Graphics2D) graphics.create();
        copy.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        for (JToggleButton button : buttons.values()) {
            int x = button.getX(), y = button.getY(), width = button.getWidth(), height = button.getHeight();
            copy.setColor(button.getModel().isRollover() ? UiColors.SURFACE_HOVER : UiColors.BG_SURFACE);
            copy.fillRoundRect(x, y, width, height, height, height);
            copy.setColor(UiColors.CARD_BORDER);
            copy.drawRoundRect(x, y, width - 1, height - 1, height, height);
        }
        selection.paint(copy);
        copy.dispose();
    }

    @Override public void removeNotify() {
        selection.stop();
        super.removeNotify();
    }

    public void select(String label) {
        JToggleButton button = buttons.get(label);
        if (button != null) button.setSelected(true);
    }
}
