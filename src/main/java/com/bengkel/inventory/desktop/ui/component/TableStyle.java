package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.config.UiColors;
import com.bengkel.inventory.desktop.config.UiMetrics;
import com.bengkel.inventory.desktop.config.UiSpacing;
import com.bengkel.inventory.desktop.config.UiTypography;
import com.formdev.flatlaf.util.UIScale;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.GridBagLayout;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

public final class TableStyle {
    private static final String HOVER_COLUMN = "inventaris.hoverColumn";
    private static final String HOVER_ROW = "inventaris.hoverRow";
    private static final String HOVER_ANIMATION = "inventaris.hoverAnimation";
    private static final Color[] HOVER_PALETTE =
            com.bengkel.inventory.desktop.ui.motion.Tween.palette(UiColors.BG_SURFACE, UiColors.SURFACE_HOVER);
    private static final String PADDING = "inventaris.tablePadding";
    private static final String ALIGNMENT = "inventaris.tableAlignment";

    private TableStyle() { }

    public static void installDefaults() {
        UIManager.put("Table.font", UiTypography.BODY);
        UIManager.put("TableHeader.font", UiTypography.TABLE_HEADER);
    }

    public static void apply(JTable table) {
        table.setRowHeight(UIScale.scale(UiMetrics.TABLE_ROW_HEIGHT));
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(UiColors.TABLE_RULE);
        table.setIntercellSpacing(new Dimension(0, UIScale.scale(1)));
        table.setBackground(UiColors.BG_SURFACE);
        table.setSelectionBackground(UiColors.TABLE_SELECT);
        table.setSelectionForeground(UiColors.TEXT_PRIMARY);
        table.setFont(UiTypography.BODY);
        table.setFillsViewportHeight(true);
        JTableHeader header = table.getTableHeader();
        header.setFont(UiTypography.TABLE_HEADER);
        header.setForeground(UiColors.TEXT_SECONDARY);
        header.setBackground(UiColors.TABLE_HEADER);
        header.setPreferredSize(new Dimension(0, UIScale.scale(UiMetrics.TABLE_HEADER_HEIGHT)));
        header.setReorderingAllowed(false);
        var headerRenderer = header.getDefaultRenderer();
        header.setDefaultRenderer((source, value, selected, focused, row, column) -> {
            Component result = headerRenderer.getTableCellRendererComponent(source, value, selected, focused, row, column);
            if (result instanceof JLabel label) {
                label.setHorizontalAlignment(alignment(source, column));
                label.setBackground(UiColors.TABLE_HEADER);
                label.setBorder(headerBorder(source));
                label.setToolTipText(tooltip(source, label, column));
            }
            return result;
        });
        table.setDefaultRenderer(Object.class, new CellRenderer());
        table.setDefaultRenderer(Number.class, new CellRenderer());
        MouseAdapter hover = new MouseAdapter() {
            private final java.awt.Cursor ordinary = table.getCursor();

            @Override public void mouseMoved(MouseEvent event) {
                int row = table.rowAtPoint(event.getPoint()), column = table.columnAtPoint(event.getPoint());
                setHoveredCell(table, row, column);
                boolean action = row >= 0 && column >= 0 && table.getColumnModel().getColumn(column)
                        .getCellRenderer() instanceof ActionCell;
                table.setCursor(action ? java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR) : ordinary);
            }

            @Override public void mouseExited(MouseEvent event) {
                setHoveredCell(table, -1, -1);
                table.setCursor(ordinary);
            }
        };
        table.putClientProperty(HOVER_ROW, -1);
        table.putClientProperty(HOVER_COLUMN, -1);
        table.putClientProperty(HOVER_ANIMATION, new RowHover(table));
        table.addMouseMotionListener(hover);
        table.addMouseListener(hover);
    }

    public static void align(JTable table, int column, int alignment) {
        int[] alignments = (int[]) table.getClientProperty(ALIGNMENT);
        if (alignments == null || alignments.length != table.getColumnCount()) {
            alignments = new int[table.getColumnCount()];
            table.putClientProperty(ALIGNMENT, alignments);
        }
        // Nilai nol dipakai sebagai tanda bahwa alignment mengikuti tipe data.
        alignments[table.convertColumnIndexToModel(column)] = alignment + 1;
    }

    private static int alignment(JTable table, int column) {
        int modelColumn = table.convertColumnIndexToModel(column);
        int[] custom = (int[]) table.getClientProperty(ALIGNMENT);
        if (custom != null && modelColumn < custom.length && custom[modelColumn] != 0) {
            return custom[modelColumn] - 1;
        }
        return Number.class.isAssignableFrom(table.getModel().getColumnClass(modelColumn))
                ? SwingConstants.RIGHT : SwingConstants.LEFT;
    }

    public static Color rowBackground(JTable table, int row, boolean selected) {
        if (selected) return UiColors.TABLE_SELECT;
        if (table.getClientProperty(HOVER_ANIMATION) instanceof RowHover hover) return hover.color(row);
        return isHovered(table, row) ? UiColors.SURFACE_HOVER : UiColors.BG_SURFACE;
    }

    public static boolean isHovered(JTable table, int row) {
        return Integer.valueOf(row).equals(table.getClientProperty(HOVER_ROW));
    }

    public static Border cellPadding() {
        int padding = UIScale.scale(UiSpacing.TABLE_CELL_PADDING);
        return BorderFactory.createEmptyBorder(0, padding, 0, padding);
    }

    public static void setPadding(JTable table, int padding) {
        table.putClientProperty(PADDING, BorderFactory.createEmptyBorder(0, UIScale.scale(padding), 0, UIScale.scale(padding)));
    }

    private static Border cellPadding(JTable table) {
        return table.getClientProperty(PADDING) instanceof Border padding ? padding : cellPadding();
    }

    private static Border headerBorder(JTable table) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, UIScale.scale(1), 0, UiColors.BORDER), cellPadding(table));
    }

    public static String tooltip(JTable table, JLabel label, int column) {
        String text = label.getText();
        int width = table.getColumnModel().getColumn(column).getWidth();
        var insets = label.getInsets();
        return text != null && label.getFontMetrics(label.getFont()).stringWidth(text)
                + insets.left + insets.right > width ? PlainText.tooltip(text) : null;
    }

    private static void setHoveredCell(JTable table, int row, int column) {
        int previousColumn = (int) table.getClientProperty(HOVER_COLUMN);
        table.putClientProperty(HOVER_COLUMN, column);
        int previous = (int) table.getClientProperty(HOVER_ROW);
        if (previous == row) {
            if (previousColumn != column) repaintRow(table, row);
            return;
        }
        table.putClientProperty(HOVER_ROW, row);
        if (table.getClientProperty(HOVER_ANIMATION) instanceof RowHover hover) hover.move(previous, row);
    }

    private static void repaintRow(JTable table, int row) {
        if (row < 0 || row >= table.getRowCount()) return;
        Rectangle bounds = table.getCellRect(row, 0, true);
        table.repaint(0, bounds.y, table.getWidth(), bounds.height);
    }

    private static final class RowHover {
        private final JTable table;
        private int entering = -1;
        private int leaving = -1;
        private double step;
        private com.bengkel.inventory.desktop.ui.motion.Animation animation;

        RowHover(JTable table) {
            this.table = table;
            table.addHierarchyListener(event -> {
                if ((event.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0
                        && !table.isShowing() && animation != null) {
                    animation.cancel();
                    step = 1;
                }
            });
        }

        void move(int previous, int next) {
            if (animation != null) animation.cancel();
            int interrupted = leaving;
            leaving = previous;
            entering = next;
            repaintRow(table, interrupted);
            animation = com.bengkel.inventory.desktop.ui.motion.AnimationManager.play(140,
                    com.bengkel.inventory.desktop.ui.motion.Easing.EASE_OUT, progress -> {
                        step = progress;
                        repaintRow(table, entering);
                        repaintRow(table, leaving);
                    }, () -> { });
        }

        Color color(int row) {
            double progress = row == entering ? step : row == leaving ? 1 - step : 0;
            return com.bengkel.inventory.desktop.ui.motion.Tween.color(HOVER_PALETTE, progress);
        }
    }

    public static JScrollPane scrollPane(JScrollPane scroll) {
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        return scroll;
    }

    public static RoundedPanel surface(Component content) {
        RoundedPanel panel = new RoundedPanel();
        panel.setShadow(false);
        panel.setOutline(null);
        panel.setLayout(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(UIScale.scale(1), UIScale.scale(1),
                UIScale.scale(1), UIScale.scale(1)));
        if (content instanceof JScrollPane scroll) scrollPane(scroll);
        panel.add(content, BorderLayout.CENTER);
        return panel;
    }

    public static final class ActionCell extends JPanel implements javax.swing.table.TableCellRenderer {
        private final PillButton button;

        public ActionCell(String label) {
            super(new GridBagLayout());
            button = new PillButton(label);
            PillButton.small(button, switch (label) {
                case "Hapus" -> "remove";
                case "Catat Pembelian" -> "soft-action";
                default -> "soft";
            });
            add(button);
        }

        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            setBackground(rowBackground(table, row, selected));
            setBorder(focused ? BorderFactory.createLineBorder(UiColors.PRIMARY) : null);
            boolean hovered = isHovered(table, row) && Integer.valueOf(column).equals(table.getClientProperty(HOVER_COLUMN));
            if (hovered && "Catat Pembelian".equals(button.getText())) setBackground(UiColors.TABLE_SELECT);
            button.getModel().setRollover(hovered || focused);
            return this;
        }
    }

    public static class CellRenderer extends DefaultTableCellRenderer {
        public CellRenderer() {
            PlainText.disableMarkup(this);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setBorder(focused ? BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiColors.PRIMARY), cellPadding(table)) : cellPadding(table));
            setBackground(rowBackground(table, row, selected));
            setForeground(UiColors.TEXT_PRIMARY);
            setHorizontalAlignment(alignment(table, column));
            setVerticalAlignment(SwingConstants.CENTER);
            setToolTipText(tooltip(table, this, column));
            return this;
        }
    }
}
