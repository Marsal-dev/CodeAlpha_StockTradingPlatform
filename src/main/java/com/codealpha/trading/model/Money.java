package com.codealpha.trading.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Helpers so every monetary value uses the same scale and rounding. */
public final class Money {
    private Money() { }

    public static BigDecimal of(String value) {
        return round(new BigDecimal(value));
    }

    public static BigDecimal of(double value) {
        return round(BigDecimal.valueOf(value));
    }

    public static BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static String format(BigDecimal value) {
        return String.format("$%,.2f", value);
    }
}
