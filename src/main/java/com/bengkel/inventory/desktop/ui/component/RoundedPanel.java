package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.formdev.flatlaf.util.UIScale;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

public class RoundedPanel extends JPanel {
    private final SoftShadow softShadow = new SoftShadow();
    private Color surface;
    private int radius;
    private boolean shadow = true;
    private boolean lifted;
    private Color outline = UiColors.CARD_BORDER;

    public RoundedPanel() {
        this(UiColors.BG_SURFACE, UiMetrics.PANEL_RADIUS);
    }

    public RoundedPanel(Color surface, int radius) {
        this.surface = surface;
        this.radius = radius;
        setOpaque(false);
    }

    public void setSurface(Color surface) { this.surface = surface; repaint(); }
    public void setRadius(int radius) { this.radius = radius; repaint(); }
    public void setShadow(boolean shadow) { this.shadow = shadow; repaint(); }
    public void setOutline(Color outline) { this.outline = outline; repaint(); }
    protected void setLifted(boolean lifted) { this.lifted = lifted; repaint(); }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D copy = (Graphics2D) graphics.create();
        copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();
        int inset = shadow ? UIScale.scale(4) : 0;
        int depth = shadow ? UIScale.scale(UiMetrics.SHADOW_DEPTH) : 0;
        int arc = Math.min(Math.min(width - inset * 2, height - depth), UIScale.scale(radius * 2));
        if (shadow && width > inset * 2 && height > depth) {
            softShadow.paint(copy, width, height, arc, lifted ? UIScale.scale(2) : 0);
        }
        if (width > inset * 2 && height > depth) {
            copy.setColor(surface);
            copy.fillRoundRect(inset, 0, width - 2 * inset, height - depth, arc, arc);
            if (outline != null) {
                copy.setColor(outline);
                copy.drawRoundRect(inset, 0, width - 2 * inset - 1, height - depth - 1, arc, arc);
            }
        }
        copy.dispose();
    }
}
