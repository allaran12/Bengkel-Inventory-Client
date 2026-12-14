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
    private double lift;
    private int liftReserve;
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
    protected void enableLift() { liftReserve = UIScale.scale(2); }
    protected void setLift(double value) { lift = value; repaint(); }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D copy = (Graphics2D) graphics.create();
        copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();
        int inset = shadow ? UIScale.scale(4) : 0;
        int depth = shadow ? UIScale.scale(UiMetrics.SHADOW_DEPTH) : 0;
        int top = liftReserve - (int) Math.round(liftReserve * lift);
        int bodyHeight = height - depth - liftReserve;
        int arc = Math.min(Math.min(width - inset * 2, bodyHeight), UIScale.scale(radius * 2));
        if (shadow && width > inset * 2 && bodyHeight > 0) {
            softShadow.paint(copy, width, height, arc, 0);
            if (lift > 0) {
                var before = copy.getComposite();
                copy.setComposite(com.bengkel.inventory.desktop.ui.motion.MotionPaint.alpha(.35 * lift));
                copy.translate(0, liftReserve);
                softShadow.paint(copy, width, height, arc, 0);
                copy.translate(0, -liftReserve);
                copy.setComposite(before);
            }
        }
        if (width > inset * 2 && bodyHeight > 0) {
            copy.setColor(surface);
            copy.fillRoundRect(inset, top, width - 2 * inset, bodyHeight, arc, arc);
            if (outline != null) {
                copy.setColor(outline);
                copy.drawRoundRect(inset, top, width - 2 * inset - 1, bodyHeight - 1, arc, arc);
            }
        }
        copy.dispose();
    }
    @Override protected void paintChildren(Graphics graphics) {
        if (lift == 0) {
            super.paintChildren(graphics);
            return;
        }
        Graphics2D copy = (Graphics2D) graphics.create();
        copy.translate(0, -(int) Math.round(liftReserve * lift));
        super.paintChildren(copy);
        copy.dispose();
    }
}
