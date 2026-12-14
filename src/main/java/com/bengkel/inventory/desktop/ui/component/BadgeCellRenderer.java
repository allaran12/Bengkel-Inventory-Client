package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.formdev.flatlaf.util.UIScale;
import java.awt.Color;
import java.awt.Component;
import java.awt.GridBagLayout;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

public class BadgeCellRenderer extends JPanel implements TableCellRenderer {
    private final Badge badge = new Badge("", UiColors.INFO_BG, UiColors.INFO);
    private final javax.swing.border.Border normalPadding = badge.getBorder();
    private final javax.swing.border.Border compactPadding =
            javax.swing.BorderFactory.createEmptyBorder(0, UIScale.scale(4), 0, UIScale.scale(4));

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
        if (text.endsWith(" barang")) {
            style(text, UiColors.INACTIVE_BG, UiColors.INACTIVE);
        } else switch (text) {
            case "Habis" -> style(text, UiColors.DANGER_BG, UiColors.DANGER);
            case "Rendah", "Stok Rendah", "Penyesuaian" -> style(text, UiColors.LOW_STOCK_BG, UiColors.LOW_STOCK);
            case "Penjualan", "Aman", "Aktif", "Selesai" -> style(text, UiColors.SUCCESS_BG, UiColors.SUCCESS);
            case "Nonaktif", "Dibatalkan" -> style(text, UiColors.INACTIVE_BG, UiColors.INACTIVE);
            default -> style(text, UiColors.INFO_BG, UiColors.INFO);
        }
        badge.setFont(UiTypography.BUTTON_SMALL);
        badge.setBorder(normalPadding);
        int width = table.getColumnModel().getColumn(column).getWidth();
        if (badge.getPreferredSize().width > width) {
            badge.setFont(UiTypography.SMALL);
            badge.setBorder(compactPadding);
        }
        setToolTipText(badge.getPreferredSize().width > width ? PlainText.tooltip(text) : null);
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
