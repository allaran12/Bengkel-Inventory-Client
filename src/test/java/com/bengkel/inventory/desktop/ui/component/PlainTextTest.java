package com.bengkel.inventory.desktop.ui.component;

import javax.swing.JTable;
import javax.swing.plaf.basic.BasicHTML;
import org.junit.jupiter.api.Test;

class PlainTextTest {
    @Test
    void treatsFormattingMarkersAsOrdinaryText() {
        String text = "<html><b>Oli</b>";
        var label = PlainText.label(text);
        org.junit.jupiter.api.Assertions.assertEquals(text, label.getText());
        org.junit.jupiter.api.Assertions.assertNull(label.getClientProperty(BasicHTML.propertyKey));

        var renderer = new TableStyle.CellRenderer();
        renderer.getTableCellRendererComponent(new JTable(1, 1), text, false, false, 0, 0);
        org.junit.jupiter.api.Assertions.assertEquals(text, renderer.getText());
        org.junit.jupiter.api.Assertions.assertNull(renderer.getClientProperty(BasicHTML.propertyKey));
    }
}
