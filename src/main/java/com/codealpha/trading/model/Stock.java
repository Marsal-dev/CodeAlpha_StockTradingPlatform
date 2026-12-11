package com.codealpha.trading.model;

import java.math.BigDecimal;

/** A tradable stock with its current and previous-close price. */
public final class Stock {
    private final String symbol;
    private final String name;
    private BigDecimal price;
    private BigDecimal previousClose;

    public Stock(String symbol, String name, BigDecimal price) {
        this.symbol = symbol.toUpperCase();
        this.name = name;
        this.price = Money.round(price);
        this.previousClose = this.price;
    }

    /** Moves to a new price; the old price becomes the previous close. */
    public void updatePrice(BigDecimal newPrice) {
        this.previousClose = price;
        this.price = Money.round(newPrice);
    }

    public BigDecimal change() {
        return price.subtract(previousClose);
    }

    public BigDecimal changePercent() {
        if (previousClose.signum() == 0) return BigDecimal.ZERO;
        return change().multiply(BigDecimal.valueOf(100))
                .divide(previousClose, 2, java.math.RoundingMode.HALF_UP);
    }

    public String getSymbol() { return symbol; }
    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getPreviousClose() { return previousClose; }
}
