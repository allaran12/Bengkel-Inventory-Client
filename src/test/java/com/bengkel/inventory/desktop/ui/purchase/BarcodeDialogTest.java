package com.bengkel.inventory.desktop.ui.purchase;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BarcodeDialogTest {
    @Test void previewUsesWholeInvoiceAndPositiveCount() {
        assertEquals(new BigDecimal("8.33"), BarcodeDialog.unitCost(new BigDecimal("100"), 12));
        assertEquals(new BigDecimal("16.67"), BarcodeDialog.unitCost(new BigDecimal("100"), 6));
        assertThrows(NumberFormatException.class, () -> BarcodeDialog.unitCost(BigDecimal.TEN, 0));
    }
}
