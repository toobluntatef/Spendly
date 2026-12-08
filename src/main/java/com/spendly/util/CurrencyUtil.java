package com.spendly.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

public final class CurrencyUtil {
    public static final String CURRENCY = "Tk";

    private CurrencyUtil() {}

    public static String format(BigDecimal amount) {
        if (amount == null) amount = BigDecimal.ZERO;
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMinimumFractionDigits(0);
        nf.setMaximumFractionDigits(2);
        return CURRENCY + " " + nf.format(amount.setScale(2, RoundingMode.HALF_UP));
    }

    public static BigDecimal parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(text.trim()).setScale(2, RoundingMode.HALF_UP);
    }
}
