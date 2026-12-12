package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

public final class TableStyle {
    private TableStyle() { }

    public static void installDefaults() {
        UIManager.put("Table.rowHeight", UiSpacing.TABLE_ROW_HEIGHT);
        UIManager.put("Table.showHorizontalLines", false);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 0));
        UIManager.put("Table.background", UiColors.BG_SURFACE);
        UIManager.put("Table.selectionBackground", UiColors.PROFILE_HOVER);
        UIManager.put("Table.selectionForeground", UiColors.TEXT_PRIMARY);
        UIManager.put("TableHeader.background", UiColors.BG_SURFACE);
        UIManager.put("TableHeader.foreground", UiColors.TEXT_SECONDARY);
    }

    public static void apply(JTable table) {
        table.setRowHeight(UiSpacing.TABLE_ROW_HEIGHT);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setBackground(UiColors.BG_SURFACE);
        table.setSelectionBackground(UiColors.PROFILE_HOVER);
        table.setSelectionForeground(UiColors.TEXT_PRIMARY);
        table.setFont(UiTypography.SMALL);
        table.setFillsViewportHeight(true);
        JTableHeader header = table.getTableHeader();
        header.setFont(UiTypography.SMALL);
        header.setForeground(UiColors.TEXT_SECONDARY);
        header.setBackground(UiColors.BG_SURFACE);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.CARD_BORDER));
        header.setReorderingAllowed(false);
        int[] hoveredRow = {-1};
        table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(java.awt.event.MouseEvent event) {
                int row = table.rowAtPoint(event.getPoint());
                if (hoveredRow[0] != row) { hoveredRow[0] = row; table.repaint(); }
            }
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseExited(java.awt.event.MouseEvent event) { hoveredRow[0] = -1; table.repaint(); }
        });
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                    boolean focused, int row, int column) {
                Component cell = super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiColors.CARD_BORDER),
                        BorderFactory.createEmptyBorder(0, UiSpacing.TABLE_CELL_PADDING, 0, UiSpacing.TABLE_CELL_PADDING)));
                setBackground(selected || hoveredRow[0] == row ? UiColors.SURFACE_HOVER : UiColors.BG_SURFACE);
                return cell;
            }
        };
        for (int column = 0; column < table.getColumnCount(); column++) {
            Object value = table.getModel().getColumnClass(column);
            if (value == String.class || value == Object.class || Number.class.isAssignableFrom((Class<?>) value)) {
                table.getColumnModel().getColumn(column).setCellRenderer(renderer);
            }
        }
    }

    public static RoundedPanel surface(Component content) {
        RoundedPanel panel = new RoundedPanel();
        panel.setLayout(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(1, 1, 1, 1));
        if (content instanceof javax.swing.JScrollPane scroll) {
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.setBorder(null);
        }
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }
}
