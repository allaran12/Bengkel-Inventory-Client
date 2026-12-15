package com.bengkel.inventory.desktop.ui.component;

import com.bengkel.inventory.desktop.ui.motion.Animation;
import com.bengkel.inventory.desktop.ui.motion.AnimationManager;
import com.bengkel.inventory.desktop.ui.motion.Easing;
import com.bengkel.inventory.desktop.ui.motion.MotionPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.HierarchyEvent;
import java.util.Arrays;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.event.TableModelEvent;
import javax.swing.table.TableModel;

public class MotionTable extends JTable {
    private static final int LIMIT = 8;
    private static final int ROW_MILLIS = 160;
    private static final int STAGGER_MILLIS = 25;
    private final Rectangle repaintBounds = new Rectangle();
    private Animation reveal;
    private Object[] previousRows;
    private boolean changePending;
    private int showingRows;
    private double elapsed;

    public MotionTable(TableModel model) {
        super(model);
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) == 0) return;
            if (isShowing()) queueReveal();
            else stopReveal();
        });
    }

    @Override public void tableChanged(TableModelEvent event) {
        super.tableChanged(event);
        if (repaintBounds != null && (event == null || event.getLastRow() == Integer.MAX_VALUE
                || event.getFirstRow() == TableModelEvent.HEADER_ROW)) queueReveal();
    }

    private void queueReveal() {
        if (changePending || !isShowing()) return;
        changePending = true;
        SwingUtilities.invokeLater(() -> {
            changePending = false;
            if (isShowing()) revealNewRows();
        });
    }

    private void revealNewRows() {
        int count = Math.min(LIMIT, getRowCount());
        int columns = getModel().getColumnCount();
        Object[] snapshot = new Object[2 + count * columns];
        snapshot[0] = getRowCount();
        snapshot[1] = columns;
        for (int viewRow = 0; viewRow < count; viewRow++) {
            int modelRow = convertRowIndexToModel(viewRow);
            for (int column = 0; column < columns; column++) {
                snapshot[2 + viewRow * columns + column] = getModel().getValueAt(modelRow, column);
            }
        }
        if (Arrays.deepEquals(snapshot, previousRows)) return;
        previousRows = snapshot;
        stopReveal();
        if (count == 0) return;
        showingRows = count;
        int length = ROW_MILLIS + (count - 1) * STAGGER_MILLIS;
        reveal = AnimationManager.play(length, Easing.LINEAR, progress -> {
            elapsed = progress * length;
            repaintPreview();
        }, () -> showingRows = 0);
    }

    private void stopReveal() {
        if (reveal != null) reveal.cancel();
        if (showingRows > 0) repaintPreview();
        showingRows = 0;
    }

    private void repaintPreview() {
        if (getColumnCount() == 0 || getRowCount() == 0) return;
        int last = Math.min(getRowCount(), showingRows) - 1;
        if (last < 0) return;
        Rectangle first = getCellRect(0, 0, true);
        Rectangle end = getCellRect(last, 0, true);
        repaintBounds.setBounds(0, first.y, getWidth(), end.y + end.height - first.y);
        repaint(repaintBounds);
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (showingRows == 0) return;
        Graphics2D g = (Graphics2D) graphics.create();
        g.setColor(getBackground());
        int count = Math.min(showingRows, getRowCount());
        for (int row = 0; row < count; row++) {
            double time = Math.clamp((elapsed - row * STAGGER_MILLIS) / ROW_MILLIS, 0, 1);
            if (time == 1 || isRowSelected(row) || getEditingRow() == row || TableStyle.isHovered(this, row)) continue;
            g.setComposite(MotionPaint.alpha(1 - Easing.EASE_OUT.applyAsDouble(time)));
            Rectangle cell = getCellRect(row, 0, true);
            g.fillRect(0, cell.y, getWidth(), Math.max(0, cell.height - getRowMargin()));
        }
        g.dispose();
    }
}
