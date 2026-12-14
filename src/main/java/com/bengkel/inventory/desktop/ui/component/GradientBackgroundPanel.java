package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.JPanel;

public final class GradientBackgroundPanel extends JPanel {
    private BufferedImage background;
    private double scale;

    public GradientBackgroundPanel(LayoutManager layout) {
        super(layout);
        setOpaque(true);
        setBackground(UiColors.BG_APP);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D copy = (Graphics2D) graphics.create();
        copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double deviceScale = copy.getTransform().getScaleX();
        int width = Math.max(1, (int) Math.ceil(getWidth() * deviceScale));
        int height = Math.max(1, (int) Math.ceil(getHeight() * deviceScale));
        if (background == null || width != background.getWidth() || height != background.getHeight()
                || scale != deviceScale) {
            scale = deviceScale;
            background = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D image = background.createGraphics();
            image.setPaint(new LinearGradientPaint(0, 0, width, height, new float[]{0, .52f, 1},
                    new java.awt.Color[]{UiColors.BG_APP_TOP, UiColors.BG_APP, UiColors.BG_APP_BOTTOM}));
            image.fillRect(0, 0, width, height);
            image.dispose();
        }
        copy.drawImage(background, 0, 0, getWidth(), getHeight(), null);
        copy.dispose();
    }
}
