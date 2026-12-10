package com.bengkel.inventory.desktop.config;

import java.awt.Font;
import javax.swing.UIManager;

public final class UiTypography {

    private static final String FAMILY = UIManager.getFont("Label.font") == null ? "SansSerif"
            : UIManager.getFont("Label.font").getFamily();

    public static final Font PAGE_TITLE = font(20, Font.BOLD);
    public static final Font SECTION_TITLE = font(15, Font.BOLD);
    public static final Font BODY = font(13, Font.PLAIN);
    public static final Font SMALL = font(12, Font.PLAIN);
    public static final Font STAT = font(26, Font.BOLD);
    public static final Font TOTAL = font(22, Font.BOLD);

    private UiTypography() {
    }

    private static Font font(int size, int style) {
        return new Font(FAMILY, style, size);
    }
}
