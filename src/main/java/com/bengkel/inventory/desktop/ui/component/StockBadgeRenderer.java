package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

public class StockBadgeRenderer extends JPanel implements TableCellRenderer {
    public StockBadgeRenderer() {
        super(new FlowLayout(FlowLayout.LEFT, 0, 0));
        setOpaque(true);
    }

    @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
            boolean focused, int row, int column) {
        removeAll();
        if (value instanceof StockStatus status) {
            Color background = status.background();
            Color foreground = status.foreground();
            add(new Badge(status.label(), background, foreground));
        } else {
            add(new Badge(value == null ? "—" : value.toString(), UiColors.INACTIVE_BG, UiColors.INACTIVE));
        }
        setBackground(selected ? UiColors.SURFACE_HOVER : UiColors.BG_SURFACE);
        setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(0, UiSpacing.TABLE_CELL_PADDING, 0, 0)));
        return this;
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
