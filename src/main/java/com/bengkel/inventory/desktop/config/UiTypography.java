package com.bengkel.inventory.desktop.config;

import com.formdev.flatlaf.util.UIScale;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;

public final class UiTypography {

    private static final String FAMILY = family("Segoe UI", Font.SANS_SERIF);

    public static final Font PAGE_TITLE = font(22, Font.BOLD);
    public static final Font SECTION_TITLE = font(15, Font.BOLD);
    public static final Font BODY = font(13, Font.PLAIN);
    public static final Font SMALL = font(12, Font.PLAIN);
    public static final Font STAT = font(26, Font.BOLD);
    public static final Font TABLE_HEADER = font(12, Font.BOLD);
    public static final Font BUTTON_SMALL = TABLE_HEADER;
    public static final Font TOTAL = font(26, Font.BOLD);
    public static final Font SIDEBAR_TITLE = font(14, Font.BOLD);
    public static final Font SIDEBAR_GROUP = font(11, Font.BOLD);
    public static final Font SIDEBAR_CAPTION = font(11, Font.PLAIN);
    public static final Font LOGIN_TITLE = font(18, Font.BOLD);
    public static final Font EMPTY_ICON = font(48, Font.PLAIN);

    public static final Font CODE = new Font(family("Consolas", Font.MONOSPACED), Font.BOLD, UIScale.scale(12));
    public static final Font HERO_TITLE = font(16, Font.BOLD);

    private static String family(String preferred, String fallback) {
        return Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())
                .contains(preferred) ? preferred : fallback;
    }

    private UiTypography() {
    }

    private static Font font(int size, int style) {
        return new Font(FAMILY, style, UIScale.scale(size));
    }
}
