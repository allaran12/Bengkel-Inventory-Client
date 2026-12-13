package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import java.awt.Color;
import java.awt.Component;
import javax.swing.JTable;

public class StockBadgeRenderer extends BadgeCellRenderer {
    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
            boolean focused, int row, int column) {
        if (value instanceof StockStatus status) {
            style(status.label(), status.background(), status.foreground());
        } else {
            style(value == null ? "—" : value.toString(), UiColors.INACTIVE_BG, UiColors.INACTIVE);
        }
        return apply(table, row, selected);
    }

    public record StockStatus(int stock, int minimum, boolean lowStock, boolean active) {
        public String label() {
            if (!active) return "Nonaktif";
            if (stock == 0) return "Habis";
            return lowStock ? "Stok Rendah" : "Aman";
        }

        public Color foreground() {
            if (!active) return UiColors.INACTIVE;
            return stock == 0 ? UiColors.DANGER : lowStock ? UiColors.LOW_STOCK : UiColors.SUCCESS;
        }

        public Color background() {
            if (!active) return UiColors.INACTIVE_BG;
            return stock == 0 ? UiColors.DANGER_BG : lowStock ? UiColors.LOW_STOCK_BG : UiColors.SUCCESS_BG;
        }
    }
}
