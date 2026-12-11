package com.codealpha.trading.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Total account value (cash + holdings) at the end of a simulated market day. */
public record PortfolioSnapshot(int day, LocalDateTime timestamp, BigDecimal totalValue)
        implements Serializable {
    private static final long serialVersionUID = 1L;
}
