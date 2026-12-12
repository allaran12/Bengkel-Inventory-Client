package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

public class RoundedPanel extends JPanel {
    private Color surface = UiColors.BG_SURFACE;
    private int radius = UiSpacing.CARD_RADIUS;
    private boolean shadow = true;
    private Color outline = UiColors.CARD_BORDER;

    public RoundedPanel() { setOpaque(false); }

    public RoundedPanel(Color surface, int radius) {
        this.surface = surface;
        this.radius = radius;
        setOpaque(false);
    }

    public void setSurface(Color surface) { this.surface = surface; repaint(); }
    public void setRadius(int radius) { this.radius = radius; repaint(); }
    public void setShadow(boolean shadow) { this.shadow = shadow; repaint(); }
    public void setOutline(Color outline) { this.outline = outline; repaint(); }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (shadow) {
            for (int layer = UiSpacing.ROUNDED_SHADOW_LAYERS; layer > 0; layer--) {
                g.setColor(new Color(UiColors.SHADOW.getRed(), UiColors.SHADOW.getGreen(), UiColors.SHADOW.getBlue(),
                        Math.max(1, UiColors.SHADOW.getAlpha() / (UiSpacing.ROUNDED_SHADOW_ALPHA_DIVISOR - layer))));
                g.fillRoundRect(0, layer, getWidth() - 1, getHeight() - layer, radius, radius);
            }
        }
        g.setColor(surface);
        int shadowBottom = shadow ? UiSpacing.ROUNDED_SHADOW_BOTTOM : 0;
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - shadowBottom, radius, radius);
        g.setColor(outline);
        g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - shadowBottom, radius, radius);
        g.dispose();
        super.paintComponent(graphics);
    }
}
