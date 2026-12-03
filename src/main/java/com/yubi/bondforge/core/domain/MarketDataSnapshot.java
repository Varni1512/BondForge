package com.yubi.bondforge.core.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Immutable market data snapshot for pricing a bond on a specific settlement date.
 *
 * @param settlementDate       Trade settlement date (must satisfy issueDate <= settlementDate < maturityDate)
 * @param marketYield          Annualized yield to maturity as a decimal (e.g., 0.055 for 5.50%)
 * @param compoundingFrequency Optional explicit yield compounding frequency (periods per year);
 *                             null indicates no explicit override is provided
 */
public record MarketDataSnapshot(
        LocalDate settlementDate,
        BigDecimal marketYield,
        Integer compoundingFrequency
) {
    public MarketDataSnapshot {
        Objects.requireNonNull(settlementDate, "settlementDate must not be null");
        Objects.requireNonNull(marketYield, "marketYield must not be null");
    }

    public MarketDataSnapshot(LocalDate settlementDate, BigDecimal marketYield) {
        this(settlementDate, marketYield, null);
    }
}
