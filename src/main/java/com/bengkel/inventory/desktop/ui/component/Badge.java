package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.formdev.flatlaf.util.UIScale;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

public class Badge extends JLabel {
    private Color fill;
    private Color outline;

    public Badge(String text, Color fill, Color foreground) {
        super(text, SwingConstants.CENTER);
        setFont(UiTypography.BUTTON_SMALL);
        setOpaque(false);
        int padding = UIScale.scale(UiMetrics.BADGE_PADDING);
        setBorder(BorderFactory.createEmptyBorder(0, padding, 0, padding));
        setColors(fill, foreground);
    }

    public final void setColors(Color fill, Color foreground) {
        this.fill = fill;
        outline = fill.equals(UiColors.SUCCESS_BG) ? UiColors.SUCCESS_BORDER
                : fill.equals(UiColors.LOW_STOCK_BG) ? UiColors.LOW_STOCK_BORDER
                : fill.equals(UiColors.DANGER_BG) ? UiColors.DANGER_BORDER
                : fill.equals(UiColors.INFO_BG) ? UiColors.INFO_BORDER : UiColors.BORDER;
        setForeground(foreground);
    }

    @Override public Dimension getPreferredSize() {
        Dimension content = super.getPreferredSize();
        return new Dimension(content.width, UIScale.scale(UiMetrics.BADGE_HEIGHT));
    }

    @Override protected void paintComponent(Graphics graphics) {
        paintSurface(graphics);
        super.paintComponent(graphics);
    }

    protected final void paintSurface(Graphics graphics) {
        Graphics2D copy = (Graphics2D) graphics.create();
        copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        copy.setColor(fill);
        copy.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        copy.setColor(outline);
        copy.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
        copy.dispose();
    }
}
