package com.bengkel.inventory.desktop.util;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.awt.image.BaseMultiResolutionImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.swing.Icon;
import javax.swing.ImageIcon;

public final class ImageUtil {

    private static final String IMAGES = "/com/bengkel/inventory/desktop/images/";

    private ImageUtil() { }

    public static Icon logo(int logicalSize) {
        BufferedImage source = load("logo.png");
        return source == null ? new LogoFallback(logicalSize) : new ImageIcon(multiResolution(source, logicalSize));
    }

    public static Icon avatar(String username, int logicalSize) {
        BufferedImage source = load("avatar.png");
        if (source == null) source = load("avatar.jpg");
        return source == null ? new InitialsFallback(username, logicalSize) : new ImageIcon(circle(source, logicalSize));
    }

    private static BufferedImage load(String name) {
        try (InputStream stream = ImageUtil.class.getResourceAsStream(IMAGES + name)) {
            return stream == null ? null : ImageIO.read(stream);
        } catch (IOException exception) {
            System.getLogger(ImageUtil.class.getName()).log(System.Logger.Level.WARNING,
                    "Gambar aplikasi tidak dapat dibaca: " + name, exception);
            return null;
        }
    }

    private static BufferedImage scale(BufferedImage source, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        quality(graphics);
        graphics.drawImage(source, 0, 0, width, height, null);
        graphics.dispose();
        return result;
    }

    private static Image circle(BufferedImage source, int size) {
        int scale = deviceScale();
        int pixels = size * scale;
        BufferedImage result = new BufferedImage(pixels, pixels, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        quality(graphics);
        graphics.setClip(new Ellipse2D.Double(0, 0, pixels, pixels));
        double factor = Math.max((double) pixels / source.getWidth(), (double) pixels / source.getHeight());
        int width = (int) Math.ceil(source.getWidth() * factor);
        int height = (int) Math.ceil(source.getHeight() * factor);
        graphics.drawImage(source, (pixels - width) / 2, (pixels - height) / 2, width, height, null);
        graphics.dispose();
        if (scale > 1) return new BaseMultiResolutionImage(scale(result, size, size), result);
        return result;
    }

    private static Image multiResolution(BufferedImage source, int size) {
        int scale = deviceScale();
        BufferedImage low = scale(source, size, size);
        return scale > 1 ? new BaseMultiResolutionImage(low, scale(source, size * scale, size * scale)) : low;
    }

    private static int deviceScale() {
        if (java.awt.GraphicsEnvironment.isHeadless()) return 1;
        return Math.max(1, (int) Math.ceil(java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice().getDefaultConfiguration().getDefaultTransform().getScaleX()));
    }

    private static void quality(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    private static final class LogoFallback implements Icon {
        private final int size;
        private LogoFallback(int size) { this.size = size; }
        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }
        @Override public void paintIcon(Component c, java.awt.Graphics g, int x, int y) {
            Graphics2D graphics = (Graphics2D) g.create(); quality(graphics);
            graphics.setColor(UiColors.PRIMARY); graphics.fill(new Ellipse2D.Double(x, y, size, size));
            graphics.setColor(UiColors.ON_PRIMARY); graphics.setFont(c.getFont().deriveFont(Font.BOLD, size * 0.42f));
            java.awt.FontMetrics metrics = graphics.getFontMetrics();
            graphics.drawString("IB", x + (size - metrics.stringWidth("IB")) / 2,
                    y + (size - metrics.getHeight()) / 2 + metrics.getAscent()); graphics.dispose();
        }
    }

    private static final class InitialsFallback implements Icon {
        private final String initials;
        private final int size;
        private InitialsFallback(String username, int size) {
            this.size = size;
            String[] words = username == null ? new String[0] : username.trim().split("\\s+");
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < Math.min(2, words.length); i++) if (!words[i].isEmpty()) result.append(words[i].substring(0, 1));
            initials = result.isEmpty() ? "?" : result.toString().toUpperCase(Locale.ROOT);
        }
        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }
        @Override public void paintIcon(Component c, java.awt.Graphics g, int x, int y) {
            Graphics2D graphics = (Graphics2D) g.create(); quality(graphics);
            graphics.setColor(UiColors.PRIMARY_SOFT); graphics.fill(new Ellipse2D.Double(x, y, size, size));
            graphics.setColor(UiColors.PRIMARY); graphics.setFont(c.getFont().deriveFont(Font.BOLD, size * 0.4f));
            java.awt.FontMetrics metrics = graphics.getFontMetrics();
            graphics.drawString(initials, x + (size - metrics.stringWidth(initials)) / 2,
                    y + (size - metrics.getHeight()) / 2 + metrics.getAscent()); graphics.dispose();
        }
    }
}
