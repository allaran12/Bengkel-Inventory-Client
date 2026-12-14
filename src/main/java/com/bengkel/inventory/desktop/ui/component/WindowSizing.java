package com.bengkel.inventory.desktop.ui.component;

import com.formdev.flatlaf.util.UIScale;
import java.awt.Dimension;
import java.awt.GraphicsConfiguration;
import java.awt.Toolkit;
import java.awt.Window;

public final class WindowSizing {
    private WindowSizing() { }

    public static Dimension withinScreen(Window window, int width, int height) {
        GraphicsConfiguration graphics = window.getGraphicsConfiguration();
        var bounds = graphics.getBounds();
        var insets = Toolkit.getDefaultToolkit().getScreenInsets(graphics);
        return new Dimension(Math.min(UIScale.scale(width), bounds.width - insets.left - insets.right),
                Math.min(UIScale.scale(height), bounds.height - insets.top - insets.bottom));
    }
}
