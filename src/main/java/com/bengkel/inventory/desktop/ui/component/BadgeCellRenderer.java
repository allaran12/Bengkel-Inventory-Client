package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import java.awt.Component;
import java.awt.FlowLayout;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

public final class BadgeCellRenderer extends JPanel implements TableCellRenderer {
    public BadgeCellRenderer() {
        super(new FlowLayout(FlowLayout.LEFT, 0, 0));
        setOpaque(false);
    }

    @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
            boolean focused, int row, int column) {
        removeAll();
        String text = value == null ? "" : value.toString();
        boolean danger = text.equalsIgnoreCase("Habis") || text.equalsIgnoreCase("Penjualan")
                || text.equalsIgnoreCase("Nonaktif");
        boolean warning = text.toLowerCase(java.util.Locale.ROOT).contains("rendah");
        boolean success = text.equalsIgnoreCase("Pembelian") || text.equalsIgnoreCase("Aman");
        java.awt.Color bg = danger ? UiColors.DANGER_BG : warning ? UiColors.LOW_STOCK_BG
                : success ? UiColors.SUCCESS_BG : UiColors.INFO_BG;
        java.awt.Color fg = danger ? UiColors.DANGER : warning ? UiColors.LOW_STOCK
                : success ? UiColors.SUCCESS : UiColors.INFO;
        add(new Badge(text, bg, fg));
        setOpaque(true);
        setBorder(javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.CARD_BORDER),
                javax.swing.BorderFactory.createEmptyBorder(0, UiSpacing.TABLE_CELL_PADDING, 0, 0)));
        setBackground(selected ? UiColors.SURFACE_HOVER : UiColors.BG_SURFACE);
        return this;
    }
}
