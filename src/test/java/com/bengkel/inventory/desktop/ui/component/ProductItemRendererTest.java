package com.bengkel.inventory.desktop.ui.component;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.bengkel.inventory.desktop.dto.ProductDto;
import java.math.BigDecimal;
import javax.swing.JLabel;
import javax.swing.JList;
import org.junit.jupiter.api.Test;

class ProductItemRendererTest {

    @Test
    void displaysProductLabelAndEmptyPlaceholder() {
        ProductDto product = new ProductDto(1L, "KG-01", "Filter Oli", 2L, "Filter",
                "pcs", BigDecimal.ZERO, BigDecimal.ZERO, 0, 0, true, "ACTIVE", null, null, true);
        ProductItemRenderer renderer = new ProductItemRenderer();

        assertEquals("KG-01 \u2014 Filter Oli (0 pcs)", ProductItemRenderer.displayText(product));
        assertEquals("Pilih barang\u2026", ProductItemRenderer.displayText(null));
        assertEquals("KG-01 \u2014 Filter Oli (0 pcs)", renderedText(renderer, product));
        assertEquals("Pilih barang\u2026", renderedText(renderer, null));
    }

    private static String renderedText(ProductItemRenderer renderer, Object value) {
        java.awt.Component component = renderer.getListCellRendererComponent(new JList<>(), value, -1, false, false);
        for (java.awt.Component child : ((java.awt.Container) component).getComponents()) {
            if (child instanceof JLabel label && java.awt.BorderLayout.CENTER.equals(
                    ((java.awt.BorderLayout) ((java.awt.Container) component).getLayout()).getConstraints(child))) {
                return label.getText();
            }
        }
        throw new AssertionError("Renderer text label missing");
    }
}
