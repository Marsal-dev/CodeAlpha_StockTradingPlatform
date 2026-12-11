package com.codealpha.trading.service;

import com.codealpha.trading.market.Market;
import com.codealpha.trading.model.Money;
import com.codealpha.trading.model.Portfolio;
import com.codealpha.trading.model.PortfolioSnapshot;
import com.codealpha.trading.model.Stock;
import com.codealpha.trading.model.Transaction;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Coordinates the market and a user's portfolio; the only place trades are executed. */
public final class TradingService {

    private final Market market;
    private final Portfolio portfolio;

    public TradingService(Market market, Portfolio portfolio) {
        this.market = market;
        this.portfolio = portfolio;
        if (portfolio.getSnapshots().isEmpty()) {
            portfolio.snapshot(this::priceOf);          // baseline at day 1
        }
    }

    public Transaction buy(String symbol, int quantity) {
        Stock s = requireStock(symbol);
        return portfolio.buy(s.getSymbol(), quantity, s.getPrice());
    }

    public Transaction sell(String symbol, int quantity) {
        Stock s = requireStock(symbol);
        return portfolio.sell(s.getSymbol(), quantity, s.getPrice());
    }

    /** Moves the market forward a day and records the portfolio's value. */
    public PortfolioSnapshot advanceDay() {
        market.advanceDay();
        return portfolio.snapshot(this::priceOf);
    }

    public BigDecimal totalValue() {
        return portfolio.totalValue(this::priceOf);
    }

    /** Overall return since the account was opened, as a percentage. */
    public BigDecimal returnPercent() {
        BigDecimal gain = totalValue().subtract(portfolio.getStartingCash());
        return gain.multiply(BigDecimal.valueOf(100))
                .divide(portfolio.getStartingCash(), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal unrealizedProfit(String symbol) {
        return portfolio.holding(symbol).map(h -> {
            BigDecimal marketValue = priceOf(symbol).multiply(BigDecimal.valueOf(h.getQuantity()));
            return Money.round(marketValue.subtract(h.getTotalCost()));
        }).orElse(BigDecimal.ZERO);
    }

    public BigDecimal priceOf(String symbol) {
        return requireStock(symbol).getPrice();
    }

    public Market getMarket() { return market; }
    public Portfolio getPortfolio() { return portfolio; }

    private Stock requireStock(String symbol) {
        return market.find(symbol).orElseThrow(
                () -> new IllegalArgumentException("Unknown stock symbol: " + symbol));
    }
}
