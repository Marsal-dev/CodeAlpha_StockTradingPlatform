package com.codealpha.trading.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Shares of one stock owned, tracked with total cost so average cost stays exact. */
public final class Holding implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String symbol;
    private int quantity;
    private BigDecimal totalCost = BigDecimal.ZERO;

    public Holding(String symbol) {
        this.symbol = symbol;
    }

    void add(int qty, BigDecimal price) {
        quantity += qty;
        totalCost = totalCost.add(price.multiply(BigDecimal.valueOf(qty)));
    }

    /** Removes shares and returns the cost basis of those shares. */
    BigDecimal remove(int qty) {
        BigDecimal basis = totalCost.multiply(BigDecimal.valueOf(qty))
                .divide(BigDecimal.valueOf(quantity), 2, RoundingMode.HALF_UP);
        quantity -= qty;
        totalCost = quantity == 0 ? BigDecimal.ZERO : totalCost.subtract(basis);
        return basis;
    }

    public BigDecimal averageCost() {
        return quantity == 0 ? BigDecimal.ZERO
                : totalCost.divide(BigDecimal.valueOf(quantity), 2, RoundingMode.HALF_UP);
    }

    public String getSymbol() { return symbol; }
    public int getQuantity() { return quantity; }
    public BigDecimal getTotalCost() { return Money.round(totalCost); }
}
