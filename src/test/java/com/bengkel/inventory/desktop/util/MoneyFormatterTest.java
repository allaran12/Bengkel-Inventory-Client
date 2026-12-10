package com.bengkel.inventory.desktop.util;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MoneyFormatterTest {

    @Test
    void formatsRupiahWithoutUnneededDecimals() {
        assertEquals("Rp 1.250.000", MoneyFormatter.format(new BigDecimal("1250000.00")));
        assertEquals("Rp 12.345,5", MoneyFormatter.format(new BigDecimal("12345.50")));
    }

    @Test
    void roundsToTwoDecimalPlaces() {
        assertEquals("Rp 1,01", MoneyFormatter.format(new BigDecimal("1.005")));
    }
}
