package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.bengkel.inventory.desktop.config.UiSpacing;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.FlowLayout;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class Badge extends JPanel {
    private final JLabel label = new JLabel();
    private Color fill = UiColors.INFO_BG;
    private Color foreground = UiColors.INFO;

    public Badge(String text, Color fill, Color foreground) {
        this.fill = fill;
        this.foreground = foreground;
        setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(0, UiSpacing.TABLE_CELL_PADDING, 0, UiSpacing.TABLE_CELL_PADDING));
        setPreferredSize(new java.awt.Dimension(label.getPreferredSize().width + UiSpacing.TABLE_CELL_PADDING * 2,
                UiSpacing.BADGE_HEIGHT));
        label.setFont(UiTypography.SIDEBAR_CAPTION);
        add(label);
        setText(text);
    }

    public void setText(String text) {
        label.setText(text);
        label.setForeground(foreground);
        setPreferredSize(new java.awt.Dimension(label.getPreferredSize().width + UiSpacing.TABLE_CELL_PADDING * 2,
                UiSpacing.BADGE_HEIGHT));
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(fill);
        g.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g.dispose();
        super.paintComponent(graphics);
    }
}
