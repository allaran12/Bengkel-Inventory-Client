package com.bengkel.inventory.desktop.ui.report;

import com.bengkel.inventory.desktop.util.MoneyFormatter;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ReportTableModelTest {

    @Test
    void moneyColumnsKeepDecimalsAndLeaveCountsUnformatted() {
        var row = JsonNodeFactory.instance.objectNode()
                .put("total", new BigDecimal("7.2E+4"))
                .put("totalKeuntungan", new BigDecimal("24000.50"))
                .put("jumlahBarang", 4);
        var model = new ReportPanel.ReportTableModel();
        model.setRows(List.of(row));

        assertEquals(BigDecimal.class, model.getColumnClass(0));
        assertEquals("Rp 72.000", MoneyFormatter.format((BigDecimal) model.getValueAt(0, 0)));
        assertEquals("Rp 24.000,5", MoneyFormatter.format((BigDecimal) model.getValueAt(0, 1)));
        assertEquals("4", model.getValueAt(0, 2));
    }
}
