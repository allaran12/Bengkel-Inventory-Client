package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.formdev.flatlaf.util.UIScale;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

final class SoftShadow {
    private static final int[] OFFSETS = {2, 6, 14};
    private static final int[] ALPHAS = {15, 13, 10};
    private static final int BLUR_STEPS = 8;
    private BufferedImage cache;
    private int cachedRadius;
    private int cachedLift;
    private double cachedScale;

    void paint(Graphics2D graphics, int width, int height, int arc, int lift) {
        double scale = graphics.getTransform().getScaleX();
        int pixelWidth = Math.max(1, (int) Math.ceil(width * scale));
        int pixelHeight = Math.max(1, (int) Math.ceil(height * scale));
        if (cache == null || cache.getWidth() != pixelWidth || cache.getHeight() != pixelHeight
                || cachedRadius != arc || cachedLift != lift || cachedScale != scale) {
            cachedRadius = arc;
            cachedLift = lift;
            cachedScale = scale;
            cache = new BufferedImage(pixelWidth, pixelHeight, BufferedImage.TYPE_INT_ARGB);
            Graphics2D image = cache.createGraphics();
            image.scale(scale, scale);
            image.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int depth = UIScale.scale(com.bengkel.inventory.desktop.config.UiMetrics.SHADOW_DEPTH);
            int side = UIScale.scale(4);
            BufferedImage layerImage = new BufferedImage(pixelWidth, pixelHeight, BufferedImage.TYPE_INT_ARGB);
            Graphics2D layerGraphics = layerImage.createGraphics();
            layerGraphics.scale(scale, scale);
            layerGraphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (int layer = OFFSETS.length - 1; layer >= 0; layer--) {
                layerGraphics.setComposite(AlphaComposite.Clear);
                layerGraphics.fillRect(0, 0, width, height);
                layerGraphics.setComposite(AlphaComposite.Src);
                int offset = UIScale.scale(OFFSETS[layer]) - lift;
                for (int step = BLUR_STEPS; step >= 0; step--) {
                    int spread = UIScale.scale(step);
                    int alpha = ALPHAS[layer] * (BLUR_STEPS - step) / BLUR_STEPS;
                    layerGraphics.setColor(UiColors.withAlpha(UiColors.PRIMARY_DARK, alpha));
                    layerGraphics.fillRoundRect(side - spread, offset - spread,
                            width - 2 * side + 2 * spread, height - depth + 2 * spread,
                            arc + spread * 2, arc + spread * 2);
                }
                image.drawImage(layerImage, 0, 0, width, height, null);
            }
            layerGraphics.dispose();
            image.setComposite(AlphaComposite.DstIn);
            int fade = Math.min(height, UIScale.scale(10));
            image.setPaint(new LinearGradientPaint(0, height - fade, 0, height,
                    new float[]{0, 1}, new Color[]{UiColors.BG_SURFACE, UiColors.TRANSPARENT}));
            image.fillRect(0, 0, width, height);
            image.dispose();
        }
        graphics.drawImage(cache, 0, 0, width, height, null);
    }
}
