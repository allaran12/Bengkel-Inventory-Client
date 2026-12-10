package com.bengkel.inventory.desktop.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class MoneyFormatter {

    private static final Locale LOCALE = Locale.forLanguageTag("id-ID");

    private MoneyFormatter() {
    }

    public static String format(BigDecimal amount) {
        if (amount == null) {
            return "Rp 0";
        }
        BigDecimal rounded = amount.setScale(2, RoundingMode.HALF_UP);
        DecimalFormat formatter = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(LOCALE));
        formatter.setRoundingMode(RoundingMode.HALF_UP);
        return "Rp " + formatter.format(rounded.stripTrailingZeros());
    }
}
