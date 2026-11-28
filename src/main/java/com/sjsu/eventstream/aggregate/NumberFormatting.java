package com.sjsu.eventstream.aggregate;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class NumberFormatting {

    private NumberFormatting() {
    }

    /** Rounds to 1 decimal place; drops the decimal point entirely for whole-number results. */
    public static String roundDropTrailingZero(double value) {
        BigDecimal rounded = BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP);
        if (rounded.stripTrailingZeros().scale() <= 0) {
            return rounded.setScale(0, RoundingMode.HALF_UP).toPlainString();
        }
        return rounded.toPlainString();
    }

    /** Rounds to 1 decimal place and always keeps that one decimal digit (used for std_dev only). */
    public static String roundKeepOneDecimal(double value) {
        BigDecimal rounded = BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP);
        if (rounded.signum() == 0) {
            // Avoid printing "-0.0" for values that rounded to negative zero.
            rounded = BigDecimal.ZERO.setScale(1);
        }
        return rounded.toPlainString();
    }
}
