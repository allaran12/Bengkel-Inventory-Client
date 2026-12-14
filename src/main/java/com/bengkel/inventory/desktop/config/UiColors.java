package com.bengkel.inventory.desktop.config;

import java.awt.Color;

public final class UiColors {

    public static final Color PRIMARY = Color.decode("#1F4E79");
    public static final Color PRIMARY_HOVER = Color.decode("#193E61");
    public static final Color PRIMARY_DARK = Color.decode("#102A40");
    public static final Color PRIMARY_SOFT = Color.decode("#E5EEF8");
    public static final Color BG_APP_TOP = Color.decode("#F7F9FC");
    public static final Color BG_APP = Color.decode("#F5F7FA");
    public static final Color BG_APP_BOTTOM = Color.decode("#EEF3F8");
    public static final Color BG_SURFACE = Color.WHITE;
    public static final Color BORDER = Color.decode("#E3E8EE");
    public static final Color CARD_BORDER = BORDER;
    public static final Color TABLE_RULE = Color.decode("#E9EDF2");
    public static final Color TABLE_HEADER_BG = Color.decode("#EDF2F6");
    public static final Color TEXT_PRIMARY = Color.decode("#182431");
    public static final Color TEXT_SECONDARY = Color.decode("#506071");
    public static final Color TEXT_DISABLED = Color.decode("#687586");
    public static final Color SURFACE_HOVER = Color.decode("#F6F9FC");
    public static final Color PROFILE_HOVER = SURFACE_HOVER;

    public static final Color DISABLED_BUTTON = Color.decode("#DAE1ED");
    public static final Color TRANSPARENT = withAlpha(BG_SURFACE, 0);

    public static final Color SIDEBAR_BG = Color.decode("#142E46");
    public static final Color SIDEBAR_TEXT = Color.decode("#DDE8F3");
    public static final Color SIDEBAR_ACTIVE = PRIMARY;
    public static final Color SIDEBAR_HOVER = Color.decode("#203B53");
    public static final Color SIDEBAR_MUTED = Color.decode("#A9BED2");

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
    public static final Color DRAWER_DIMMER = new Color(0, 0, 0, 77);
    public static final Color LOGIN_OVERLAY = withAlpha(PRIMARY_DARK, 179);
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
