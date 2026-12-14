package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.dto.ProductDto;
import com.formdev.flatlaf.util.UIScale;
import java.awt.FlowLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

public final class StockChip extends JPanel {
    private final JLabel label = PlainText.label("");
    private final Badge value = new Badge("—", UiColors.INFO_BG, UiColors.INFO);

    public StockChip() {
        super(new FlowLayout(FlowLayout.LEFT, UIScale.scale(UiSpacing.XS), 0));
        setOpaque(false);
        add(label);
        add(value);
        showStock(null, 0, false);
    }

    public void showStock(ProductDto product, int available, boolean purchase) {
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
        value.setColors(UiColors.SUCCESS_BG, UiColors.SUCCESS);
        value.setText(product.stok() + " " + product.satuan()
                + (purchase ? " (Bertambah +" : " (Berkurang −") + changed + ")");
    }
}
