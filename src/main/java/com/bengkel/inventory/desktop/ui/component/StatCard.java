package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.formdev.flatlaf.util.UIScale;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

public final class StatCard extends RoundedPanel {
    private final JLabel amount = new JLabel();
    private final JLabel detail = new JLabel();
    private final Timer transition = new Timer(UiMetrics.ANIMATION_TICK, event -> updateHover());
    private float hover;
    private float start;
    private float target;
    private long startedAt;

    public StatCard(String title, String icon, Color iconBackground, Color iconForeground, Runnable open) {
        super(UiColors.BG_SURFACE, UiMetrics.STAT_RADIUS);
        setOutline(null);
        setLayout(new BorderLayout());
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        getAccessibleContext().setAccessibleName(title);
        int horizontalPadding = UIScale.scale(UiSpacing.MD);
        int verticalPadding = UIScale.scale(UiSpacing.SM + UiSpacing.XS);
        setBorder(BorderFactory.createEmptyBorder(verticalPadding, horizontalPadding,
                verticalPadding + UIScale.scale(UiMetrics.SHADOW_DEPTH), horizontalPadding));

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        JPanel heading = new JPanel(new BorderLayout(UIScale.scale(UiSpacing.SM), 0));
        heading.setOpaque(false);
        heading.setAlignmentX(LEFT_ALIGNMENT);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, UIScale.scale(UiMetrics.ICON_BADGE_SIZE)));
        heading.add(new IconBadge(icon, UiMetrics.STAT_ICON_SIZE, UiMetrics.ICON_BADGE_SIZE,
                UiMetrics.ICON_BADGE_SIZE, iconBackground, iconForeground), BorderLayout.WEST);
        JLabel label = new JLabel(title);
        label.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        label.setForeground(UiColors.TEXT_PRIMARY);
        heading.add(label, BorderLayout.CENTER);
        stack.add(heading);
        stack.add(Box.createVerticalStrut(UIScale.scale(UiSpacing.XS)));
        amount.setAlignmentX(LEFT_ALIGNMENT);
        amount.setFont(UiTypography.STAT);
        amount.setForeground(UiColors.TEXT_PRIMARY);
        stack.add(amount);
        stack.add(Box.createVerticalStrut(UIScale.scale(UiSpacing.XS)));
        detail.setAlignmentX(LEFT_ALIGNMENT);
        detail.setForeground(UiColors.TEXT_SECONDARY);
        detail.setFont(UiTypography.SMALL);
        stack.add(detail);
        add(stack, BorderLayout.CENTER);

        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "open");
        getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "open");
        getActionMap().put("open", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event) { open.run(); }
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                if (javax.swing.SwingUtilities.isLeftMouseButton(event)) open.run();
            }
            @Override public void mouseEntered(MouseEvent event) { animate(true); }
            @Override public void mouseExited(MouseEvent event) { animate(false); }
        });
        addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent event) { repaint(); }
            @Override public void focusLost(FocusEvent event) { repaint(); }
        });
        showValue("…", "");
    }

    @Override public Dimension getPreferredSize() {
        return new Dimension(0, Math.max(super.getPreferredSize().height, UIScale.scale(UiMetrics.STAT_HEIGHT)));
    }

    public void showValue(String value, String caption) {
        amount.setText(value);
        amount.setToolTipText(value);
        detail.setText(caption.isEmpty() ? " " : caption);
    }

    public void setLoading(boolean loading) {
        if (loading) amount.setText("…");
    }

    public void setValueColor(Color color) {
        amount.setForeground(color);
    }

    private void animate(boolean entered) {
        start = hover;
        target = entered ? 1 : 0;
        startedAt = System.nanoTime();
        setLifted(entered);
        transition.restart();
    }

    private void updateHover() {
        float progress = Math.min(1, (System.nanoTime() - startedAt) / (UiMetrics.HOVER_MILLIS * 1_000_000f));
        hover = start + (target - start) * progress;
        setSurface(UiColors.mix(UiColors.BG_SURFACE, UiColors.SURFACE_HOVER, hover));
        if (progress >= 1) transition.stop();
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (!hasFocus()) return;
        Graphics2D copy = (Graphics2D) graphics.create();
        copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int inset = UIScale.scale(UiSpacing.SM);
        int arc = UIScale.scale(UiMetrics.STAT_RADIUS);
        copy.setColor(UiColors.PRIMARY);
        copy.setStroke(new java.awt.BasicStroke(UIScale.scale(UiMetrics.FOCUS_WIDTH)));
        copy.drawRoundRect(inset, inset / 2, getWidth() - 2 * inset,
                getHeight() - UIScale.scale(UiMetrics.SHADOW_DEPTH) - inset, arc, arc);
        copy.dispose();
    }

    @Override public void removeNotify() {
        transition.stop();
        super.removeNotify();
    }
}
