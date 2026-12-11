package com.codealpha.trading.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Immutable record of a completed buy or sell. */
public record Transaction(Type type, String symbol, int quantity, BigDecimal price,
                          LocalDateTime timestamp) implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Type { BUY, SELL }

    public BigDecimal total() {
        return Money.round(price.multiply(BigDecimal.valueOf(quantity)));
    }
}
