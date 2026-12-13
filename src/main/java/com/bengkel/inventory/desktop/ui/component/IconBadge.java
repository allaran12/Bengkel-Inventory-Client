package com.bengkel.inventory.desktop.ui.component;

import com.formdev.flatlaf.util.UIScale;
import com.formdev.flatlaf.extras.FlatSVGIcon;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;
import javax.swing.JPanel;

public class IconBadge extends JPanel {
    private final Icon icon;
    private final Color background;
    private final int size;
    private final int radius;

    public IconBadge(String resource, int iconSize, int size, int radius, Color background, Color foreground) {
        this.icon = new FlatSVGIcon(resource, iconSize, iconSize)
                .setColorFilter(new FlatSVGIcon.ColorFilter(ignored -> foreground));
        this.background = background;
        this.size = UIScale.scale(size);
        this.radius = UIScale.scale(radius);
        setOpaque(false);
        setPreferredSize(new Dimension(this.size, this.size));
        setMinimumSize(new Dimension(this.size, this.size));
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(background);
        g.fillRoundRect(0, 0, size, size, radius, radius);
        int x = (size - icon.getIconWidth()) / 2;
        int y = (size - icon.getIconHeight()) / 2;
        icon.paintIcon(this, g, x, y);
        g.dispose();
    }
}
