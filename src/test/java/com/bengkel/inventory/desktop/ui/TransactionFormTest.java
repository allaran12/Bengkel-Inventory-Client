package com.bengkel.inventory.desktop.ui;

import com.bengkel.inventory.desktop.ui.purchase.PurchasePanel;
import com.bengkel.inventory.desktop.ui.sale.SalePanel;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class TransactionFormTest {
    @Test
    void formsConstructWithTheReducedSetOfVisibleColumns() {
        assertDoesNotThrow(() -> SwingUtilities.invokeAndWait(() -> {
            new PurchasePanel(null, null, null);
            new SalePanel(null, null, true);
            new SalePanel(null, null, false);
        }));
    }
}
