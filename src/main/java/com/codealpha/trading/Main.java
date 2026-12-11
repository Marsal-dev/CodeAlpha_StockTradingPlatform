package com.codealpha.trading;

import com.codealpha.trading.market.Market;
import com.codealpha.trading.model.Holding;
import com.codealpha.trading.model.Money;
import com.codealpha.trading.model.Portfolio;
import com.codealpha.trading.model.PortfolioSnapshot;
import com.codealpha.trading.model.Stock;
import com.codealpha.trading.model.Transaction;
import com.codealpha.trading.persistence.PortfolioRepository;
import com.codealpha.trading.service.TradingService;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;

/** Console front-end for the Stock Trading Platform. */
public final class Main {

    private static final Path SAVE_FILE = Path.of("portfolio.dat");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Scanner in = new Scanner(System.in);
    private final PortfolioRepository repository = new PortfolioRepository(SAVE_FILE);
    private TradingService service;

    public static void main(String[] args) {
        new Main().run();
    }

    private void run() {
        System.out.println("=== Stock Trading Platform (simulation) ===");
        service = startSession();
        boolean running = true;
        while (running) {
            printMenu();
            String choice = prompt("Choose an option");
            if (choice == null) break;
            try {
                switch (choice.trim()) {
                    case "1" -> showMarket();
                    case "2" -> trade(true);
                    case "3" -> trade(false);
                    case "4" -> showPortfolio();
                    case "5" -> showTransactions();
                    case "6" -> showPerformance();
                    case "7" -> advanceDay();
                    case "0" -> running = false;
                    default -> System.out.println("Invalid option.");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
        save();
        System.out.println("Session saved. Goodbye!");
    }

    private TradingService startSession() {
        Market market = Market.withDefaultStocks(new Random());
        if (repository.exists()) {
            try {
                PortfolioRepository.SavedState state = repository.load();
                market.restorePrices(state.prices());
                System.out.println("Welcome back, " + state.portfolio().getOwner() + "! Portfolio restored.");
                return new TradingService(market, state.portfolio());
            } catch (IOException e) {
                System.out.println("Could not read saved portfolio (" + e.getMessage() + "). Starting fresh.");
            }
        }
        String name = prompt("Enter your name");
        if (name == null || name.isBlank()) name = "Trader";
        Portfolio p = new Portfolio(name.trim(), Money.of("10000.00"));
        System.out.println("New account created with " + Money.format(p.getStartingCash()) + " virtual cash.");
        return new TradingService(market, p);
    }

    private void printMenu() {
        System.out.println("""

                1. Market data
                2. Buy shares
                3. Sell shares
                4. My portfolio
                5. Transaction history
                6. Performance over time
                7. Advance market one day
                0. Save and exit""");
    }

    private void showMarket() {
        System.out.printf("%-6s %-18s %11s %10s %8s%n", "Symbol", "Company", "Price", "Change", "Change%");
        for (Stock s : service.getMarket().all()) {
            System.out.printf("%-6s %-18s %11s %10s %7s%%%n", s.getSymbol(), s.getName(),
                    Money.format(s.getPrice()), signed(s.change()), s.changePercent().toPlainString());
        }
    }

    private void trade(boolean buying) {
        String symbol = prompt("Symbol");
        Integer qty = readInt("Quantity");
        if (symbol == null || qty == null) return;
        Transaction t = buying ? service.buy(symbol, qty) : service.sell(symbol, qty);
        System.out.printf("%s %d x %s @ %s = %s%n", t.type() == Transaction.Type.BUY ? "Bought" : "Sold",
                t.quantity(), t.symbol(), Money.format(t.price()), Money.format(t.total()));
        System.out.println("Cash available: " + Money.format(service.getPortfolio().getCash()));
    }

    private void showPortfolio() {
        Portfolio p = service.getPortfolio();
        System.out.println("Account: " + p.getOwner() + " | Day " + p.getDay());
        if (p.getHoldings().isEmpty()) {
            System.out.println("No open positions.");
        } else {
            System.out.printf("%-6s %6s %11s %11s %13s %12s%n",
                    "Symbol", "Qty", "Avg cost", "Price", "Market value", "Unrealized");
            for (Holding h : p.getHoldings().values()) {
                BigDecimal price = service.priceOf(h.getSymbol());
                System.out.printf("%-6s %6d %11s %11s %13s %12s%n", h.getSymbol(), h.getQuantity(),
                        Money.format(h.averageCost()), Money.format(price),
                        Money.format(price.multiply(BigDecimal.valueOf(h.getQuantity()))),
                        signed(service.unrealizedProfit(h.getSymbol())));
            }
        }
        System.out.println("Cash:            " + Money.format(p.getCash()));
        System.out.println("Realized P/L:    " + signed(p.getRealizedProfit()));
        System.out.println("Total value:     " + Money.format(service.totalValue()));
        System.out.println("Return overall:  " + service.returnPercent().toPlainString() + "%");
    }

    private void showTransactions() {
        var list = service.getPortfolio().getTransactions();
        if (list.isEmpty()) {
            System.out.println("No transactions yet.");
            return;
        }
        for (Transaction t : list) {
            System.out.printf("%s  %-4s %-6s %5d @ %10s  total %12s%n", t.timestamp().format(TIME), t.type(),
                    t.symbol(), t.quantity(), Money.format(t.price()), Money.format(t.total()));
        }
    }

    private void showPerformance() {
        Portfolio p = service.getPortfolio();
        System.out.printf("%-5s %-17s %14s %10s%n", "Day", "Time", "Total value", "vs start");
        for (PortfolioSnapshot s : p.getSnapshots()) {
            BigDecimal diff = s.totalValue().subtract(p.getStartingCash());
            System.out.printf("%-5d %-17s %14s %10s%n", s.day(), s.timestamp().format(TIME),
                    Money.format(s.totalValue()), signed(diff));
        }
    }

    private void advanceDay() {
        PortfolioSnapshot s = service.advanceDay();
        System.out.println("Market moved to day " + s.day() + ". Portfolio value: " + Money.format(s.totalValue()));
    }

    private void save() {
        Map<String, BigDecimal> prices = new LinkedHashMap<>();
        service.getMarket().all().forEach(s -> prices.put(s.getSymbol(), s.getPrice()));
        try {
            repository.save(new PortfolioRepository.SavedState(service.getPortfolio(), prices));
        } catch (IOException e) {
            System.out.println("Could not save portfolio: " + e.getMessage());
        }
    }

    private Integer readInt(String label) {
        String raw = prompt(label);
        if (raw == null) return null;
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Quantity must be a whole number.");
        }
    }

    private String prompt(String label) {
        System.out.print(label + ": ");
        return in.hasNextLine() ? in.nextLine() : null;
    }

    private static String signed(BigDecimal v) {
        return (v.signum() > 0 ? "+" : "") + Money.format(v);
    }
}
