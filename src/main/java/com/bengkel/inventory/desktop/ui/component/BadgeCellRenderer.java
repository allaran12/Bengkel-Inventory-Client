package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridBagLayout;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

public class BadgeCellRenderer extends JPanel implements TableCellRenderer {
    private final Badge badge = new Badge("", UiColors.INFO_BG, UiColors.INFO);

    public BadgeCellRenderer() {
        super(new GridBagLayout());
        setOpaque(true);
        add(badge);
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
            boolean focused, int row, int column) {
        String text = switch (value == null ? "" : value.toString()) {
            case "ACTIVE" -> "Aktif";
            case "INACTIVE" -> "Nonaktif";
            default -> value == null ? "" : value.toString();
        };
        switch (text) {
            case "Habis", "Penjualan" -> style(text, UiColors.DANGER_BG, UiColors.DANGER);
            case "Stok Rendah" -> style(text, UiColors.LOW_STOCK_BG, UiColors.LOW_STOCK);
            case "Pembelian", "Aman", "Aktif", "Selesai" -> style(text, UiColors.SUCCESS_BG, UiColors.SUCCESS);
            case "Nonaktif", "Dibatalkan" -> style(text, UiColors.INACTIVE_BG, UiColors.INACTIVE);
            default -> style(text, UiColors.INFO_BG, UiColors.INFO);
        }
        return apply(table, row, selected);
    }

    protected final void style(String text, Color fill, Color foreground) {
        badge.setText(text);
        badge.setColors(fill, foreground);
    }

    protected final Component apply(JTable table, int row, boolean selected) {
        setBackground(TableStyle.rowBackground(table, row, selected));
        return this;
    }
}
