package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.dto.ProductDto;
import com.formdev.flatlaf.util.UIScale;
import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.bengkel.inventory.desktop.ui.motion.Easing;
import com.bengkel.inventory.desktop.ui.motion.Tween;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import javax.swing.JLabel;
import javax.swing.JPanel;

public final class StockChip extends JPanel {
    private final JLabel label = PlainText.label("");
    private static final java.awt.Color[] SAVED_COLORS = Tween.palette(UiColors.INFO_BG, UiColors.SUCCESS_BG);
    private Animation transition;
    private final AnimatedBadge value = new AnimatedBadge();

    public StockChip() {
        super(new WrappingFlowLayout(FlowLayout.LEFT, UIScale.scale(UiSpacing.XS), 0));
        setOpaque(false);
        add(label);
        add(value);
        showStock(null, 0, false);
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) stopTransition();
        });
    }

    @Override public java.awt.Dimension getMinimumSize() {
        return getPreferredSize();
    }

    public void showStock(ProductDto product, int available, boolean purchase) {
        stopTransition();
        label.setText(product == null ? "Stok tersedia:"
                : purchase ? "Stok gudang " + product.namaBarang() + ":"
                : "Stok " + product.namaBarang() + " tersedia:");
        value.setText(product == null ? "—" : available + " " + product.satuan());
        value.setToolTipText(null);
        if (product == null || available > product.stokMinimum()) value.setColors(UiColors.INFO_BG, UiColors.INFO);
        else if (available <= 0) value.setColors(UiColors.DANGER_BG, UiColors.DANGER);
        else value.setColors(UiColors.LOW_STOCK_BG, UiColors.LOW_STOCK);
        value.repaint();
    }

    public void showSaved(ProductDto product, int changed, boolean purchase) {
        showStock(product, product.stok(), purchase);
        long before = Math.max(0, (long) product.stok() + (purchase ? -changed : changed));
        String result = purchase ? " (Bertambah +" + changed
                + (product.stok() > product.stokMinimum() ? " — Stok Aman!)" : ")")
                : " (Berkurang −" + changed + " otomatis!)";
        String detail = " " + product.satuan() + result;
        String finalText = product.stok() + detail;
        value.setText(finalText);
        value.setToolTipText(finalText);
        transition = AnimationManager.play(300, Easing.EASE_OUT, progress -> {
            value.setColors(Tween.color(SAVED_COLORS, progress), UiColors.SUCCESS);
            value.frame = Math.round(Tween.lerp(before, product.stok(), progress)) + detail;
            value.repaint();
        }, () -> {
            value.frame = null;
            value.repaint();
        });
    }

    private void stopTransition() {
        if (transition != null) {
            transition.cancel();
            transition = null;
        }
        value.frame = null;
    }

    private static final class AnimatedBadge extends Badge {
        private String frame;

        AnimatedBadge() { super("—", UiColors.INFO_BG, UiColors.INFO); }

        @Override protected void paintComponent(Graphics graphics) {
            if (frame == null) {
                super.paintComponent(graphics);
                return;
            }
            paintSurface(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(getForeground());
            g.setFont(getFont());
            var metrics = g.getFontMetrics();
            int x = Math.max(0, (getWidth() - metrics.stringWidth(frame)) / 2);
            g.drawString(frame, x, (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent());
            g.dispose();
        }
    }
}
