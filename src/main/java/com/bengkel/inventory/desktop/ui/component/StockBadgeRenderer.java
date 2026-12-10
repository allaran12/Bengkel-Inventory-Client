package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import java.awt.Component;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

public class StockBadgeRenderer extends JLabel implements TableCellRenderer {

    public StockBadgeRenderer() {
        setOpaque(true);
        setHorizontalAlignment(LEADING);
        setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
    }

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
            boolean focused, int row, int column) {
        if (value instanceof StockStatus status) {
            setText(status.label());
            setForeground(status.foreground());
            setBackground(status.background());
        } else {
            setText(value == null ? "—" : value.toString());
            setForeground(UiColors.TEXT_SECONDARY);
            setBackground(UiColors.INACTIVE_BG);
        }
        setBorder(selected
                ? BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiColors.PRIMARY),
                        BorderFactory.createEmptyBorder(2, 7, 2, 7))
                : BorderFactory.createEmptyBorder(3, 8, 3, 8));
        return this;
    }

    public record StockStatus(int stock, int minimum, boolean lowStock, boolean active) {
        public String label() {
            if (!active) {
                return "— Nonaktif";
            }
            if (stock == 0) {
                return "✕ Habis";
            }
            if (lowStock) {
                return "! Stok Rendah";
            }
            return "✓ Aman";
        }

        public java.awt.Color foreground() {
            if (!active) {
                return UiColors.INACTIVE;
            }
            return stock == 0 ? UiColors.DANGER : lowStock ? UiColors.LOW_STOCK : UiColors.SUCCESS;
        }

        public java.awt.Color background() {
            if (!active) {
                return UiColors.INACTIVE_BG;
            }
            return stock == 0 ? UiColors.DANGER_BG : lowStock ? UiColors.LOW_STOCK_BG : UiColors.SUCCESS_BG;
        }
    }
}
