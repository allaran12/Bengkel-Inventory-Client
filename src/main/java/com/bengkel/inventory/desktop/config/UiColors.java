package com.bengkel.inventory.desktop.config;

import java.awt.Color;

public final class UiColors {

    public static final Color PRIMARY = Color.decode("#1F4E79");
    public static final Color PRIMARY_HOVER = Color.decode("#183F63");
    public static final Color PRIMARY_DARK = Color.decode("#16324F");
    public static final Color PRIMARY_SOFT = Color.decode("#E5EEF8");
    public static final Color BG_APP = Color.decode("#F5F7FA");
    public static final Color BG_SURFACE = Color.WHITE;
    public static final Color BORDER = Color.decode("#D9DEE4");
    public static final Color CARD_BORDER = Color.decode("#E3E8EE");
    public static final Color TABLE_HEADER = Color.decode("#EEF2F6");
    public static final Color TABLE_SELECT = Color.decode("#DCE8F5");
    public static final Color READ_ONLY = Color.decode("#F0F2F6");
    public static final Color LOW_STOCK_TINT = Color.decode("#FFFBEA");
    public static final Color EMPTY_STOCK_TINT = Color.decode("#FFF3F1");
    public static final Color SUCCESS_BORDER = Color.decode("#9BD3AE");
    public static final Color LOW_STOCK_BORDER = Color.decode("#E6B800");
    public static final Color INFO_BORDER = Color.decode("#A9C4E2");
    public static final Color TABLE_RULE = Color.decode("#E3E8EE");
    public static final Color TEXT_PRIMARY = Color.decode("#1F2933");
    public static final Color TEXT_SECONDARY = Color.decode("#52606D");
    public static final Color TEXT_DISABLED = Color.decode("#9AA5B1");
    public static final Color SURFACE_HOVER = Color.decode("#F8FAFC");
    public static final Color PROFILE_HOVER = SURFACE_HOVER;

    public static final Color DISABLED_BUTTON = Color.decode("#DAE1ED");
    public static final Color TRANSPARENT = withAlpha(BG_SURFACE, 0);

    public static final Color SIDEBAR_BG = PRIMARY_DARK;
    public static final Color SIDEBAR_TEXT = Color.decode("#E6EDF5");
    public static final Color SIDEBAR_ACTIVE = PRIMARY;
    public static final Color SIDEBAR_HOVER = mix(SIDEBAR_BG, BG_SURFACE, .08f);
    public static final Color SIDEBAR_MUTED = Color.decode("#9FB3C8");

    public static final Color SUCCESS = Color.decode("#1E6B3A");
    public static final Color SUCCESS_BG = Color.decode("#E3F4E8");
    public static final Color LOW_STOCK = Color.decode("#7A5200");
    public static final Color LOW_STOCK_BG = Color.decode("#FFF3C4");
    public static final Color DANGER = Color.decode("#A1271E");
    public static final Color DANGER_BG = Color.decode("#FDE4E1");
    public static final Color DANGER_BORDER = Color.decode("#F0A49B");
    public static final Color DANGER_ACTION = Color.decode("#B42318");
    public static final Color ON_PRIMARY = BG_SURFACE;
    public static final Color SHADOW = withAlpha(PRIMARY_DARK, 14);
    public static final Color DRAWER_DIMMER = withAlpha(SIDEBAR_BG, 89);
    public static final Color LOGIN_OVERLAY = withAlpha(SIDEBAR_BG, 191);
    public static final Color INFO = PRIMARY;
    public static final Color INFO_BG = PRIMARY_SOFT;
    public static final Color INACTIVE = Color.decode("#52606D");
    public static final Color INACTIVE_BG = Color.decode("#EEF1F4");

    private UiColors() {
    }

    public static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
    }

    public static Color mix(Color from, Color to, float fraction) {
        return new Color(
                Math.round(from.getRed() + (to.getRed() - from.getRed()) * fraction),
                Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * fraction),
                Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * fraction));
    }
}
