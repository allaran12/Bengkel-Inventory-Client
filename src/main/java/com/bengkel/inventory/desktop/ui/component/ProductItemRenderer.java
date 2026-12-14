package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.dto.ProductDto;
import java.awt.BorderLayout;
import java.awt.Component;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;

public final class ProductItemRenderer extends JPanel implements ListCellRenderer<Object> {

    public static final String PLACEHOLDER = "Pilih barang\u2026";
    private final JLabel text = PlainText.label("");
    private final JLabel badge = new JLabel();

    public ProductItemRenderer() {
        super(new BorderLayout(UiSpacing.SM, 0));
        setBorder(BorderFactory.createEmptyBorder(UiSpacing.XS, UiSpacing.SM, UiSpacing.XS, UiSpacing.SM));
        add(text, BorderLayout.CENTER);
        add(badge, BorderLayout.EAST);
    }

    public static String displayText(ProductDto product) {
        return product == null ? PLACEHOLDER
                : product.kodeBarang() + " \u2014 " + product.namaBarang() + " (" + product.stok() + " " + product.satuan() + ")";
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index,
            boolean selected, boolean focused) {
        ProductDto product = value instanceof ProductDto dto ? dto : null;
        text.setText(displayText(product));
        boolean inactive = product != null && "INACTIVE".equals(product.status());
        boolean outOfStock = product != null && product.stok() == 0;
        badge.setText(outOfStock ? "Habis" : inactive ? "Nonaktif" : "");
        badge.setForeground(selected ? list.getSelectionForeground()
                : outOfStock ? UiColors.DANGER : UiColors.TEXT_SECONDARY);
        setBackground(selected ? list.getSelectionBackground() : list.getBackground());
        text.setForeground(selected ? list.getSelectionForeground()
                : product == null ? UiColors.TEXT_DISABLED : inactive ? UiColors.TEXT_SECONDARY : UiColors.TEXT_PRIMARY);
        setOpaque(true);
        return this;
    }

    public static boolean matches(ProductDto product, String query) {
        if (product == null) return false;
        String value = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return value.isEmpty() || product.kodeBarang().toLowerCase(Locale.ROOT).contains(value)
                || product.namaBarang().toLowerCase(Locale.ROOT).contains(value);
    }
}
