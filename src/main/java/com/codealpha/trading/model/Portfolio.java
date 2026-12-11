package com.codealpha.trading.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A user's cash, holdings, trade history and performance snapshots. */
public final class Portfolio implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String owner;
    private final BigDecimal startingCash;
    private BigDecimal cash;
    private BigDecimal realizedProfit = BigDecimal.ZERO;
    private int day = 0;
    private final LinkedHashMap<String, Holding> holdings = new LinkedHashMap<>();
    private final ArrayList<Transaction> transactions = new ArrayList<>();
    private final ArrayList<PortfolioSnapshot> snapshots = new ArrayList<>();

    public Portfolio(String owner, BigDecimal startingCash) {
        if (startingCash.signum() <= 0) {
            throw new IllegalArgumentException("Starting cash must be positive.");
        }
        this.owner = owner;
        this.startingCash = Money.round(startingCash);
        this.cash = this.startingCash;
    }

    public Transaction buy(String symbol, int quantity, BigDecimal price) {
        requirePositive(quantity);
        BigDecimal cost = Money.round(price.multiply(BigDecimal.valueOf(quantity)));
        if (cost.compareTo(cash) > 0) {
            throw new IllegalStateException("Insufficient funds: need " + Money.format(cost)
                    + " but only " + Money.format(cash) + " available.");
        }
        cash = cash.subtract(cost);
        holdings.computeIfAbsent(symbol, Holding::new).add(quantity, price);
        return record(Transaction.Type.BUY, symbol, quantity, price);
    }

    public Transaction sell(String symbol, int quantity, BigDecimal price) {
        requirePositive(quantity);
        Holding h = holdings.get(symbol);
        int owned = h == null ? 0 : h.getQuantity();
        if (quantity > owned) {
            throw new IllegalStateException("You only own " + owned + " share(s) of " + symbol + ".");
        }
        BigDecimal proceeds = Money.round(price.multiply(BigDecimal.valueOf(quantity)));
        BigDecimal basis = h.remove(quantity);
        cash = cash.add(proceeds);
        realizedProfit = realizedProfit.add(proceeds.subtract(basis));
        if (h.getQuantity() == 0) holdings.remove(symbol);
        return record(Transaction.Type.SELL, symbol, quantity, price);
    }

    /** Cash plus the market value of all holdings, using the supplied price lookup. */
    public BigDecimal totalValue(java.util.function.Function<String, BigDecimal> priceOf) {
        BigDecimal total = cash;
        for (Holding h : holdings.values()) {
            total = total.add(priceOf.apply(h.getSymbol()).multiply(BigDecimal.valueOf(h.getQuantity())));
        }
        return Money.round(total);
    }

    public PortfolioSnapshot snapshot(java.util.function.Function<String, BigDecimal> priceOf) {
        day++;
        PortfolioSnapshot s = new PortfolioSnapshot(day, LocalDateTime.now(), totalValue(priceOf));
        snapshots.add(s);
        return s;
    }

    private Transaction record(Transaction.Type type, String symbol, int qty, BigDecimal price) {
        Transaction t = new Transaction(type, symbol, qty, Money.round(price), LocalDateTime.now());
        transactions.add(t);
        return t;
    }

    private static void requirePositive(int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be a positive whole number.");
    }

    public Optional<Holding> holding(String symbol) { return Optional.ofNullable(holdings.get(symbol)); }
    public String getOwner() { return owner; }
    public BigDecimal getStartingCash() { return startingCash; }
    public BigDecimal getCash() { return cash; }
    public BigDecimal getRealizedProfit() { return Money.round(realizedProfit); }
    public int getDay() { return day; }
    public Map<String, Holding> getHoldings() { return Collections.unmodifiableMap(holdings); }
    public List<Transaction> getTransactions() { return Collections.unmodifiableList(transactions); }
    public List<PortfolioSnapshot> getSnapshots() { return Collections.unmodifiableList(snapshots); }
}
