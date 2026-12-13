package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.formdev.flatlaf.util.UIScale;
import java.awt.Graphics2D;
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
            for (int layer = OFFSETS.length - 1; layer >= 0; layer--) {
                int offset = UIScale.scale(OFFSETS[layer]) - lift;
                for (int step = BLUR_STEPS; step >= 1; step--) {
                    int spread = UIScale.scale(step);
                    image.setColor(UiColors.withAlpha(UiColors.PRIMARY_DARK,
                            (ALPHAS[layer] * (BLUR_STEPS + 1 - step) + 25) / 32));
                    image.fillRoundRect(side - spread, offset - spread,
                            width - 2 * side + 2 * spread, height - depth + 2 * spread,
                            arc + spread * 2, arc + spread * 2);
                }
            }
            image.dispose();
        }
        graphics.drawImage(cache, 0, 0, width, height, null);
    }
}
