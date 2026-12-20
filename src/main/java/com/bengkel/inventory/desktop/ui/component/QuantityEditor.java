package com.bengkel.inventory.desktop.ui.component;

import javax.swing.DefaultCellEditor;
import javax.swing.JTextField;

public final class QuantityEditor extends DefaultCellEditor {
    public QuantityEditor() {
        super(new JTextField());
    }

    @Override public boolean stopCellEditing() {
        JTextField field = (JTextField) getComponent();
        try {
            if (Integer.parseInt(field.getText().strip()) > 0) {
                field.putClientProperty("JComponent.outline", null);
                field.setToolTipText(null);
                return super.stopCellEditing();
            }
        } catch (NumberFormatException invalid) {
            field.selectAll();
        }
        field.putClientProperty("JComponent.outline", "error");
        field.setToolTipText("Jumlah harus bilangan bulat positif.");
        field.requestFocusInWindow();
        return false;
    }
}
