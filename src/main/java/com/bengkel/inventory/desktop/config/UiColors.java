package com.bengkel.inventory.desktop.config;

import java.awt.Color;

public final class UiColors {

    public static final Color PRIMARY = Color.decode("#0E5A55");
    public static final Color PRIMARY_HOVER = Color.decode("#0B4A46");
    public static final Color PRIMARY_DARK = Color.decode("#0B3B38");
    public static final Color PRIMARY_SOFT = Color.decode("#DDF3F0");
    public static final Color BG_APP_TOP = Color.decode("#F4FBFA");
    public static final Color BG_APP = Color.decode("#EAF7F5");
    public static final Color BG_APP_BOTTOM = Color.decode("#E0F2EF");
    public static final Color BG_SURFACE = Color.WHITE;
    public static final Color BORDER = Color.decode("#DCEBE9");
    public static final Color CARD_BORDER = BORDER;
    public static final Color TABLE_RULE = Color.decode("#E3EFED");
    public static final Color TEXT_PRIMARY = Color.decode("#10302E");
    public static final Color TEXT_SECONDARY = Color.decode("#4F6B68");
    public static final Color TEXT_DISABLED = Color.decode("#8FA5A2");
    public static final Color TEXT_QUIET = Color.decode("#3E5552");
    public static final Color SURFACE_HOVER = Color.decode("#F2FAF9");
    public static final Color PROFILE_HOVER = SURFACE_HOVER;

    public static final Color DISABLED_BUTTON = Color.decode("#CFE0DD");
    public static final Color TRANSPARENT = withAlpha(BG_SURFACE, 0);

    public static final Color SIDEBAR_BG = BG_SURFACE;
    public static final Color SIDEBAR_TEXT = TEXT_QUIET;
    public static final Color SIDEBAR_ACTIVE = PRIMARY_DARK;
    public static final Color SIDEBAR_GROUP = Color.decode("#587370");
    public static final Color SIDEBAR_HOVER = SURFACE_HOVER;
    public static final Color SIDEBAR_MUTED = TEXT_SECONDARY;
    public static final Color SIDEBAR_ICON = Color.decode("#E6F2F0");
    public static final Color SIDEBAR_ICON_ACTIVE = withAlpha(BG_SURFACE, 41);

    public static final Color STAT_PRODUCTS = Color.decode("#BFE8E2");
    public static final Color STAT_LOW = Color.decode("#FCEBB0");
    public static final Color STAT_EMPTY = Color.decode("#F8CFCB");
    public static final Color STAT_PURCHASE = Color.decode("#D4D6F7");
    public static final Color STAT_SALE = Color.decode("#DDF2B8");
    public static final Color STAT_PROFIT = Color.decode("#C6EBD0");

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
