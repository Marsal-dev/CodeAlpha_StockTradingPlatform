package com.codealpha.trading;

import com.codealpha.trading.market.Market;
import com.codealpha.trading.model.Money;
import com.codealpha.trading.model.Portfolio;
import com.codealpha.trading.model.Stock;
import com.codealpha.trading.persistence.PortfolioRepository;
import com.codealpha.trading.service.TradingService;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Random;

/** Dependency-free tests. Run with: java -ea -cp out com.codealpha.trading.TradingTests */
public final class TradingTests {

    public static void main(String[] args) throws Exception {
        buySellAndPnl();
        rejectsBadTrades();
        marketStaysPositive();
        persistenceRoundTrip();
        System.out.println("All trading tests passed.");
    }

    private static TradingService newService() {
        Market m = new Market(new Random(42));
        m.list(new Stock("ABC", "ABC Corp", Money.of("100.00")));
        return new TradingService(m, new Portfolio("Tester", Money.of("1000.00")));
    }

    private static void buySellAndPnl() {
        TradingService s = newService();
        s.buy("abc", 4);                                          // cost 400
        eq(s.getPortfolio().getCash(), "600.00", "cash after buy");
        s.getMarket().find("ABC").orElseThrow().updatePrice(Money.of("110.00"));
        eq(s.unrealizedProfit("ABC"), "40.00", "unrealized");
        eq(s.totalValue(), "1040.00", "total value");
        s.sell("ABC", 2);                                         // proceeds 220, basis 200
        eq(s.getPortfolio().getRealizedProfit(), "20.00", "realized");
        eq(s.getPortfolio().holding("ABC").orElseThrow().averageCost(), "100.00", "avg cost");
        s.sell("ABC", 2);
        check(s.getPortfolio().holding("ABC").isEmpty(), "position closed");
        eq(s.returnPercent(), "4.00", "return %");
    }

    private static void rejectsBadTrades() {
        TradingService s = newService();
        expectFail(() -> s.buy("ABC", 11), "overspend");
        expectFail(() -> s.buy("ABC", 0), "zero qty");
        expectFail(() -> s.sell("ABC", 1), "sell unowned");
        expectFail(() -> s.buy("ZZZ", 1), "unknown symbol");
    }

    private static void marketStaysPositive() {
        TradingService s = newService();
        for (int i = 0; i < 2000; i++) s.advanceDay();
        check(s.priceOf("ABC").compareTo(Money.of("1.00")) >= 0, "price floor");
        check(s.getPortfolio().getSnapshots().size() == 2001, "snapshots recorded");
    }

    private static void persistenceRoundTrip() throws Exception {
        TradingService s = newService();
        s.buy("ABC", 3);
        Path tmp = Files.createTempFile("pf", ".dat");
        PortfolioRepository repo = new PortfolioRepository(tmp);
        repo.save(new PortfolioRepository.SavedState(s.getPortfolio(), Map.of("ABC", s.priceOf("ABC"))));
        Portfolio back = repo.load().portfolio();
        check(back.holding("ABC").orElseThrow().getQuantity() == 3, "holding restored");
        eq(back.getCash(), "700.00", "cash restored");
        check(back.getTransactions().size() == 1, "history restored");
        Files.delete(tmp);
    }

    private static void expectFail(Runnable r, String what) {
        try { r.run(); throw new AssertionError("Expected failure: " + what); }
        catch (IllegalArgumentException | IllegalStateException expected) { /* ok */ }
    }

    private static void eq(BigDecimal actual, String expected, String what) {
        check(actual.compareTo(new BigDecimal(expected)) == 0, what + " expected " + expected + " got " + actual);
    }

    private static void check(boolean c, String what) {
        if (!c) throw new AssertionError("FAILED: " + what);
    }
}
