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
    private static final String KIND = PillButton.class.getName() + ".kind";

    static boolean isPill(AbstractButton button) { return "pill".equals(button.getClientProperty(KIND)); }
    static boolean isRemove(AbstractButton button) { return "remove".equals(button.getClientProperty(KIND)); }
    static boolean isSuccess(AbstractButton button) { return "success".equals(button.getClientProperty(KIND)); }
    static boolean usesAnimatedFocus(AbstractButton button) { return button.getClientProperty(KIND) != null; }

    public static void complete(AbstractButton button, String text) {
        complete(button, text, false);
    }

    public static void complete(AbstractButton button, String text, boolean trailingCheck) {
        var check = new SuccessMark(button);
        style(button, "success");
        button.setText(text);
        button.setIcon(check);
        button.setDisabledIcon(check);
        button.setHorizontalTextPosition(trailingCheck ? LEFT : RIGHT);
        check.start();
    }

    public static void saving(AbstractButton button, String text) {
        style(button, "saving");
        var spinner = new MotionSpinner(UiColors.ON_PRIMARY);
        button.setText(text);
        button.setIcon(spinner);
        button.setDisabledIcon(spinner);
        button.setEnabled(false);
        spinner.start(button);
    }

    public PillButton(String text) {
        super(text);
        setFont(UiTypography.BUTTON_SMALL);
        style(this, "link");
    }

    public static void style(AbstractButton button, String kind) {
        if (button.getIcon() instanceof SuccessMark check) check.stop();
        if (button.getIcon() instanceof MotionSpinner spinner) spinner.stop();
        if (button.getIcon() instanceof SuccessMark || button.getIcon() instanceof MotionSpinner) {
            button.setIcon(null);
            button.setDisabledIcon(null);
            button.setHorizontalTextPosition(RIGHT);
        }
        button.putClientProperty(KIND, kind);
        Color background = switch (kind) {
            case "primary", "saving" -> UiColors.PRIMARY;
            case "danger" -> UiColors.DANGER_ACTION;
            case "soft", "soft-action" -> UiColors.PRIMARY_SOFT;
            case "success" -> UiColors.SUCCESS;
            default -> UiColors.BG_SURFACE;
        };
        Color foreground = switch (kind) {
            case "primary", "danger", "success", "saving" -> UiColors.ON_PRIMARY;
            case "outline", "link", "soft", "soft-action" -> UiColors.PRIMARY;
            case "remove" -> UiColors.DANGER;
            default -> UiColors.TEXT_PRIMARY;
        };
        Color border = switch (kind) {
            case "primary", "danger", "success", "saving" -> background;
            case "outline" -> UiColors.PRIMARY;
            case "link", "soft", "soft-action", "remove" -> UiColors.TRANSPARENT;
            default -> UiColors.BORDER;
        };
        Color hover = switch (kind) {
            case "primary" -> UiColors.PRIMARY_HOVER;
            case "soft" -> UiColors.TABLE_SELECT;
            case "soft-action" -> UiColors.PRIMARY;
            case "success" -> UiColors.SUCCESS;
            case "danger" -> UiColors.DANGER;
            case "outline", "link" -> UiColors.PRIMARY_SOFT;
            case "remove" -> UiColors.EMPTY_STOCK_TINT;
            default -> UiColors.SURFACE_HOVER;
        };
        Color pressed = "primary".equals(kind) ? UiColors.PRIMARY_DARK
                : "danger".equals(kind) ? UiColors.DANGER : UiColors.PRIMARY_SOFT;
        button.putClientProperty(FlatClientProperties.STYLE, Map.ofEntries(
                entry("arc", "pill".equals(kind) ? UiMetrics.PILL_RADIUS : UiMetrics.FORM_RADIUS), entry("minimumWidth", 0),
                entry("minimumHeight", UiSpacing.BUTTON_HEIGHT), entry("background", background),
                entry("foreground", foreground), entry("borderColor", border), entry("hoverBackground", hover),
                entry("hoverForeground", "soft-action".equals(kind) ? UiColors.ON_PRIMARY : foreground),
                entry("focusedForeground", "soft-action".equals(kind) ? UiColors.ON_PRIMARY : foreground),
                entry("pressedBackground", pressed), entry("focusedBackground", hover),
                entry("disabledBackground", switch (kind) {
                    case "saving" -> UiColors.PRIMARY;
                    case "success" -> UiColors.SUCCESS;
                    default -> UiColors.DISABLED_BUTTON;
                }),
                entry("disabledText", "success".equals(kind) || "saving".equals(kind)
                        ? UiColors.ON_PRIMARY : UiColors.TEXT_DISABLED)));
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

    public static javax.swing.Icon outlineIcon(String name, Color color) {
        return new com.formdev.flatlaf.extras.FlatSVGIcon(
                "com/bengkel/inventory/desktop/icons/" + name, UiSpacing.ICON_SIZE, UiSpacing.ICON_SIZE)
                .setColorFilter(new com.formdev.flatlaf.extras.FlatSVGIcon.ColorFilter(ignored -> color));
    }

    public static void styleCalendar(com.github.lgooddatepicker.components.DatePicker picker) {
        javax.swing.JTextField date = picker.getComponentDateTextField();
        date.setBorder(javax.swing.UIManager.getBorder("TextField.border"));
        date.putClientProperty(FlatClientProperties.STYLE, "arc:" + UiMetrics.FORM_RADIUS);
        JButton toggle = picker.getComponentToggleCalendarButton();
        toggle.setText("");
        toggle.setIcon(outlineIcon("calendar.svg", UiColors.PRIMARY));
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
