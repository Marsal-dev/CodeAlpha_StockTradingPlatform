# Stock Trading Platform (Simulation)

CodeAlpha Java Programming Internship - **Task 2**.

A console simulation of a stock market where a user starts with $10,000 of virtual cash, buys and sells shares, and tracks portfolio performance over simulated days. Prices are fictional.

## Features
- Market data display: price, daily change and percent change
- Buy / sell with validation (insufficient funds, shares not owned, unknown symbols)
- Portfolio view: average cost, market value, unrealized and realized P/L, total return
- Full transaction history
- Performance over time: a snapshot of total value is recorded each simulated day
- Market simulation: bounded random walk (max +/-5% per day, $1 price floor)
- Persistence: portfolio, history and prices saved to `portfolio.dat` on exit and restored on start

## Design
| Package | Contents |
|---|---|
| `model` | `Stock`, `Holding`, `Portfolio`, `Transaction`, `PortfolioSnapshot`, `Money` |
| `market` | `Market`: stock listing and price simulation |
| `service` | `TradingService`: the only place trades are executed |
| `persistence` | `PortfolioRepository`: file I/O via Java serialization |

Money uses `BigDecimal` with a single rounding policy (`Money`) to avoid floating-point errors. Average cost is derived from total cost, so partial sells keep the cost basis exact.

## Build, test and run
Requires **JDK 17+**. No external libraries.

```bash
mkdir -p out && javac -d out $(find src -name "*.java")
java -ea -cp out com.codealpha.trading.TradingTests   # tests
java -cp out com.codealpha.trading.Main               # run
```
(Windows PowerShell: `mkdir out; javac -d out (Get-ChildItem -Recurse src -Filter *.java).FullName`)

## Suggested demo flow
`1` market -> `2` buy AAPL 10 -> `7` advance day (x3) -> `4` portfolio -> `6` performance -> `0` exit, then relaunch to show persistence.
