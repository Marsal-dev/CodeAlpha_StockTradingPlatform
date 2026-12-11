package com.codealpha.trading.market;

import com.codealpha.trading.model.Money;
import com.codealpha.trading.model.Stock;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/** Simulated stock market: a fixed set of stocks whose prices follow a bounded random walk. */
public final class Market {

    private static final double MAX_DAILY_MOVE = 0.05;           // +/- 5% per day
    private static final BigDecimal MIN_PRICE = Money.of("1.00");

    private final Map<String, Stock> stocks = new LinkedHashMap<>();
    private final Random random;

    public Market(Random random) {
        this.random = random;
    }

    /** A market pre-loaded with a handful of sample (fictional price) tickers. */
    public static Market withDefaultStocks(Random random) {
        Market m = new Market(random);
        m.list(new Stock("AAPL", "Apple Inc.", Money.of("189.50")));
        m.list(new Stock("GOOG", "Alphabet Inc.", Money.of("140.25")));
        m.list(new Stock("MSFT", "Microsoft Corp.", Money.of("378.90")));
        m.list(new Stock("AMZN", "Amazon.com Inc.", Money.of("151.80")));
        m.list(new Stock("TSLA", "Tesla Inc.", Money.of("248.40")));
        m.list(new Stock("NVDA", "NVIDIA Corp.", Money.of("495.20")));
        return m;
    }

    public void list(Stock stock) {
        stocks.put(stock.getSymbol(), stock);
    }

    public Optional<Stock> find(String symbol) {
        return symbol == null ? Optional.empty() : Optional.ofNullable(stocks.get(symbol.trim().toUpperCase()));
    }

    public Collection<Stock> all() {
        return Collections.unmodifiableCollection(stocks.values());
    }

    /** Advances the market by one day, moving each price by a random amount. */
    public void advanceDay() {
        for (Stock s : stocks.values()) {
            double move = (random.nextDouble() * 2 - 1) * MAX_DAILY_MOVE;
            BigDecimal next = s.getPrice().multiply(BigDecimal.valueOf(1 + move));
            s.updatePrice(next.max(MIN_PRICE));
        }
    }

    /** Restores each stock's price from a saved state (used when loading). */
    public void restorePrices(Map<String, BigDecimal> prices) {
        prices.forEach((sym, price) -> find(sym).ifPresent(s -> s.updatePrice(price)));
    }
}
