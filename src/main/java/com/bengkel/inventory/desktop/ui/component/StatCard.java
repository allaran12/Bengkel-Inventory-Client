package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.formdev.flatlaf.util.UIScale;
import java.awt.BorderLayout;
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
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.bengkel.inventory.desktop.ui.motion.Easing;
import com.bengkel.inventory.desktop.ui.motion.Tween;

public final class StatCard extends RoundedPanel {
    private final AnimatedAmount amount = new AnimatedAmount();
    private final JLabel detail = new JLabel();
    private Animation transition;
    private Animation countUp;
    private java.math.BigDecimal shownValue;
    private java.math.BigDecimal targetValue;
    private final java.awt.Color[] hoverColors;
    private double hover;

    public StatCard(String title, String icon, Runnable open) {
        super(UiColors.BG_SURFACE, UiMetrics.STAT_RADIUS);
        java.awt.Color iconBg = switch (title) {
            case "Stok Rendah" -> UiColors.LOW_STOCK_BG;
            case "Stok Habis" -> UiColors.DANGER_BG;
            case "Estimasi Keuntungan" -> UiColors.SUCCESS_BG;
            default -> UiColors.PRIMARY_SOFT;
        };
        java.awt.Color iconColor = switch (title) {
            case "Stok Rendah" -> UiColors.LOW_STOCK;
            case "Stok Habis" -> UiColors.DANGER;
            case "Estimasi Keuntungan" -> UiColors.SUCCESS;
            default -> UiColors.PRIMARY;
        };
        hoverColors = Tween.palette(UiColors.CARD_BORDER, switch (title) {
            case "Stok Rendah" -> UiColors.LOW_STOCK_BORDER;
            case "Stok Habis" -> UiColors.DANGER_BORDER;
            default -> UiColors.INFO_BORDER;
        });
        setOutline(UiColors.CARD_BORDER);
        setLayout(new BorderLayout());
        setFocusable(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        getAccessibleContext().setAccessibleName(title);
        int padding = UIScale.scale(UiSpacing.MD);
        setBorder(BorderFactory.createEmptyBorder(padding - UIScale.scale(UiSpacing.XS), padding,
                UIScale.scale(UiMetrics.SHADOW_DEPTH), padding));

        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        JPanel heading = new JPanel(new BorderLayout(UIScale.scale(UiSpacing.SM), 0));
        heading.setOpaque(false);
        heading.setAlignmentX(LEFT_ALIGNMENT);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, UIScale.scale(UiMetrics.ICON_BADGE_SIZE)));
        heading.add(new IconBadge(icon, UiMetrics.STAT_ICON_SIZE, UiMetrics.ICON_BADGE_SIZE,
                UiMetrics.ICON_BADGE_SIZE, iconBg, iconColor), BorderLayout.WEST);
        JLabel label = new JLabel(title);
        label.setFont(UiTypography.BODY.deriveFont(java.awt.Font.BOLD));
        label.setForeground(UiColors.TEXT_PRIMARY);
        heading.add(label, BorderLayout.CENTER);
        stack.add(heading);
        stack.add(Box.createVerticalStrut(UIScale.scale(UiSpacing.XS)));
        amount.setAlignmentX(LEFT_ALIGNMENT);
        amount.setFont(UiTypography.STAT);
        amount.setForeground(iconBg == UiColors.LOW_STOCK_BG || iconBg == UiColors.DANGER_BG ? iconColor : UiColors.TEXT_PRIMARY);
        stack.add(amount);
        detail.setAlignmentX(LEFT_ALIGNMENT);
        detail.setForeground(UiColors.TEXT_SECONDARY);
        detail.setFont(UiTypography.SMALL);
        stack.add(detail);
        add(stack, BorderLayout.CENTER);
        setPreferredSize(new Dimension(0, UIScale.scale(UiMetrics.STAT_HEIGHT)));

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

    public void showValue(String value, String caption) {
        amount.show(value);
        amount.setToolTipText(value);
        detail.setText(caption);
    }

    public void showValue(java.math.BigDecimal value, java.util.function.Function<java.math.BigDecimal, String> format,
                          String caption) {
        if (value == null) { showValue("—", caption); return; }
        detail.setText(caption);
        if (targetValue != null && targetValue.compareTo(value) == 0) return;
        if (countUp != null) countUp.cancel();
        targetValue = value;
        java.math.BigDecimal from = shownValue == null ? java.math.BigDecimal.ZERO : shownValue;
        java.math.BigDecimal difference = value.subtract(from);
        int scale = Math.max(0, value.stripTrailingZeros().scale());
        countUp = AnimationManager.play(500, Easing.EASE_OUT, progress -> {
            shownValue = progress == 1 ? value : from.add(difference.multiply(java.math.BigDecimal.valueOf(progress)))
                    .setScale(scale, java.math.RoundingMode.HALF_UP);
            amount.show(format.apply(shownValue));
        }, () -> {
            String exact = format.apply(value);
            amount.setToolTipText(exact);
            amount.getAccessibleContext().setAccessibleName(exact);
        });
    }

    private void animate(boolean entered) {
        if (transition != null) transition.cancel();
        double start = hover;
        transition = AnimationManager.play(UiMetrics.HOVER_MILLIS, Easing.EASE_OUT, progress -> {
            hover = Tween.lerp(start, entered ? 1 : 0, progress);
            setOutline(Tween.color(hoverColors, hover));
            setLifted(hover >= .5);
        }, () -> { });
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

    private static final class AnimatedAmount extends JLabel {
        private final java.awt.Font[] sizes = {
                UiTypography.STAT, UiTypography.STAT.deriveFont((float) UIScale.scale(23)),
                UiTypography.STAT.deriveFont((float) UIScale.scale(20)),
                UiTypography.STAT.deriveFont((float) UIScale.scale(17))
        };
        private String value = "…";

        void show(String text) {
            if (value.equals(text)) return;
            value = text;
            repaint();
        }

        @Override public Dimension getPreferredSize() {
            return new Dimension(0, getFontMetrics(sizes[0]).getHeight());
        }

        @Override public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D copy = (Graphics2D) graphics.create();
            copy.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            copy.setColor(getForeground());
            var actual = sizes[sizes.length - 1];
            for (var size : sizes) {
                if (getFontMetrics(size).stringWidth(value) <= getWidth()) {
                    actual = size;
                    break;
                }
            }
            copy.setFont(actual);
            var metrics = copy.getFontMetrics();
            copy.drawString(value, 0, (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            copy.dispose();
        }
    }

    @Override public void removeNotify() {
        if (transition != null) transition.cancel();
        if (countUp != null) countUp.cancel();
        super.removeNotify();
    }
}
