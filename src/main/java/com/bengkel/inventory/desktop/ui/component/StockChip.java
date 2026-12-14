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
import javax.swing.JLabel;
import javax.swing.JPanel;

public final class StockChip extends JPanel {
    private final JLabel label = PlainText.label("");
    private static final java.awt.Color[] SAVED_COLORS = Tween.palette(UiColors.INFO_BG, UiColors.SUCCESS_BG);
    private Animation transition;
    private final Badge value = new Badge("—", UiColors.INFO_BG, UiColors.INFO);

    public StockChip() {
        super(new FlowLayout(FlowLayout.LEFT, UIScale.scale(UiSpacing.XS), 0));
        setOpaque(false);
        add(label);
        add(value);
        showStock(null, 0, false);
    }

    @Override public java.awt.Dimension getMinimumSize() {
        return getPreferredSize();
    }

    public void showStock(ProductDto product, int available, boolean purchase) {
        if (transition != null) transition.cancel();
        label.setText(product == null ? "Stok tersedia:"
                : purchase ? "Stok gudang " + product.namaBarang() + ":"
                : "Stok " + product.namaBarang() + " tersedia:");
        value.setText(product == null ? "—" : available + " " + product.satuan());
        if (product == null || available > product.stokMinimum()) value.setColors(UiColors.INFO_BG, UiColors.INFO);
        else if (available <= 0) value.setColors(UiColors.DANGER_BG, UiColors.DANGER);
        else value.setColors(UiColors.LOW_STOCK_BG, UiColors.LOW_STOCK);
        value.repaint();
    }

    public void showSaved(ProductDto product, int changed, boolean purchase) {
        showStock(product, product.stok(), purchase);
        int before = Math.max(0, product.stok() + (purchase ? -changed : changed));
        String detail = " " + product.satuan() + (purchase ? " (Bertambah +" : " (Berkurang −") + changed + ")";
        transition = AnimationManager.play(300, Easing.EASE_OUT, progress -> {
            value.setColors(Tween.color(SAVED_COLORS, progress), UiColors.SUCCESS);
            value.setText(Math.round(Tween.lerp(before, product.stok(), progress)) + detail);
            value.repaint();
        }, () -> { });
    }

    @Override public void removeNotify() {
        if (transition != null) transition.cancel();
        super.removeNotify();
    }
}
