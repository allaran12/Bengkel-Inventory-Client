package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.util.UIScale;
import java.awt.Color;
import java.awt.Cursor;
import java.util.Map;
import static java.util.Map.entry;
import java.awt.Dimension;
import javax.swing.AbstractButton;
import javax.swing.JButton;

public class PillButton extends JButton {

    public PillButton(String text) {
        super(text);
        setFont(UiTypography.BUTTON_SMALL);
        style(this, "link");
    }

    public static void style(AbstractButton button, String kind) {
        Color background = switch (kind) {
            case "primary" -> UiColors.PRIMARY;
            case "danger" -> UiColors.DANGER_ACTION;
            case "soft" -> UiColors.PRIMARY_SOFT;
            case "success" -> UiColors.SUCCESS;
            default -> UiColors.BG_SURFACE;
        };
        Color foreground = switch (kind) {
            case "primary", "danger", "success" -> UiColors.ON_PRIMARY;
            case "outline", "link", "soft" -> UiColors.PRIMARY;
            default -> UiColors.TEXT_PRIMARY;
        };
        Color border = switch (kind) {
            case "primary", "danger", "success" -> background;
            case "outline" -> UiColors.PRIMARY;
            case "link", "soft" -> UiColors.TRANSPARENT;
            default -> UiColors.BORDER;
        };
        Color hover = switch (kind) {
            case "primary" -> UiColors.PRIMARY_HOVER;
            case "soft" -> UiColors.TABLE_SELECT;
            case "success" -> UiColors.SUCCESS;
            case "danger" -> UiColors.DANGER;
            case "outline", "link" -> UiColors.PRIMARY_SOFT;
            default -> UiColors.SURFACE_HOVER;
        };
        Color pressed = "primary".equals(kind) ? UiColors.PRIMARY_DARK
                : "danger".equals(kind) ? UiColors.DANGER : UiColors.PRIMARY_SOFT;
        button.putClientProperty(FlatClientProperties.STYLE, Map.ofEntries(
                entry("arc", "pill".equals(kind) ? UiMetrics.PILL_RADIUS : UiMetrics.FORM_RADIUS), entry("minimumWidth", 0),
                entry("minimumHeight", UiSpacing.BUTTON_HEIGHT), entry("background", background),
                entry("foreground", foreground), entry("borderColor", border), entry("hoverBackground", hover),
                entry("pressedBackground", pressed), entry("focusedBackground", hover),
                entry("disabledBackground", UiColors.DISABLED_BUTTON), entry("disabledText", UiColors.TEXT_DISABLED)));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    public static void small(AbstractButton button, String kind) {
        style(button, kind);
        button.setFont(UiTypography.BUTTON_SMALL);
        button.setMargin(new java.awt.Insets(0, UiSpacing.XS, 0, UiSpacing.XS));
        button.setPreferredSize(null);
        Dimension preferred = button.getPreferredSize();
        button.setPreferredSize(new Dimension(preferred.width, UIScale.scale(UiMetrics.TABLE_ACTION_HEIGHT)));
    }

    public static void styleCalendar(com.github.lgooddatepicker.components.DatePicker picker) {
        javax.swing.JTextField date = picker.getComponentDateTextField();
        date.setBorder(javax.swing.UIManager.getBorder("TextField.border"));
        date.putClientProperty(FlatClientProperties.STYLE, "arc:" + UiMetrics.FORM_RADIUS);
        JButton toggle = picker.getComponentToggleCalendarButton();
        toggle.setText("");
        toggle.setIcon(new com.formdev.flatlaf.extras.FlatSVGIcon(
                "com/bengkel/inventory/desktop/icons/calendar.svg", UiSpacing.ICON_SIZE, UiSpacing.ICON_SIZE)
                .setColorFilter(new com.formdev.flatlaf.extras.FlatSVGIcon.ColorFilter(ignored -> UiColors.PRIMARY)));
        toggle.getAccessibleContext().setAccessibleName("Buka kalender");
        style(toggle, "secondary");
    }

    public static final class IconButton extends PillButton {
        public IconButton(String label, javax.swing.Icon icon) {
            super("");
            setIcon(icon);
            setForeground(UiColors.PRIMARY);
            setToolTipText(label);
            getAccessibleContext().setAccessibleName(label);
            style(this, "secondary");
            int size = UIScale.scale(UiSpacing.BUTTON_HEIGHT);
            setPreferredSize(new Dimension(size, size));
        }
    }
}
