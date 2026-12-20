package com.bengkel.inventory.desktop.ui;

import static org.junit.jupiter.api.Assertions.*;

import com.bengkel.inventory.desktop.dto.ProductDto;
import com.bengkel.inventory.desktop.ui.component.MoneyField;
import com.bengkel.inventory.desktop.ui.component.ProductComboBox;
import com.bengkel.inventory.desktop.ui.component.QuantityEditor;
import com.bengkel.inventory.desktop.util.TransactionReference;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

class TransactionControlsTest {
    private ProductDto item(long id) {
        return new ProductDto(id, "OLI-" + id, "Oli", 1L, "Mesin", "botol",
                BigDecimal.TEN, new BigDecimal("15"), 10, 1, false, "ACTIVE", null, new BigDecimal("12.50"), true);
    }

    @Test void discountIsIndependentOfManualPrice() {
        var item = item(1);
        assertEquals(new BigDecimal("15"), item.hargaJual());
        assertEquals(new BigDecimal("12.50"), item.effectivePrice());
        var restored = new ProductDto(1L, "A", "Oli", 1L, "Mesin", "pcs", BigDecimal.TEN,
                item.hargaJual(), 5, 1, false, "ACTIVE", null, null, true);
        assertEquals(item.hargaJual(), restored.effectivePrice());
    }

    @Test void barcodeDisambiguatesLots() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var field = new ProductComboBox();
            field.setProducts(List.of(item(1), item(2)));
            assertTrue(field.match("Oli").isEmpty());
            assertEquals(2L, field.match("oli-2").orElseThrow().id());
        });
    }

    @Test void rejectAmbiguousMoneyAndInvalidQuantity() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            var amount = new MoneyField();
            amount.setText("12.500,50");
            assertEquals(new BigDecimal("12500.50"), amount.getValue());
            for (String invalid : List.of("", "1e8", "1.2.300", "-2", "1,324", "10000000000000", "12 3")) {
                amount.setText(invalid);
                assertThrows(NumberFormatException.class, amount::getValue);
            }
            var editor = new QuantityEditor();
            var field = (JTextField) editor.getComponent();
            for (String invalid : List.of("", "-2", "1,5", "0", "2147483648")) {
                field.setText(invalid);
                assertFalse(editor.stopCellEditing());
            }
            field.setText("4");
            assertTrue(editor.stopCellEditing());
        });
    }

    @Test void eachNewDraftHasASeparateReference() {
        String reference = TransactionReference.next();
        assertTrue(reference.matches("[a-f0-9]{32}"));
        assertNotEquals(reference, TransactionReference.next());
    }
}
