package com.yubi.bondforge.core.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Deterministic bond valuation output containing both monetary values (in {@code currency},
 * scaled to {@code faceValue}) and normalized quotes per 100 of face value.
 */
public record BondPricingResult(
        String isin,
        String currency,
        LocalDate settlementDate,
        BigDecimal marketYield,
        CompoundingConvention compoundingConvention,
        Integer effectiveCompoundingFrequency,
        BigDecimal dirtyPrice,
        BigDecimal accruedInterest,
        BigDecimal cleanPrice,
        BigDecimal dirtyPricePer100,
        BigDecimal accruedInterestPer100,
        BigDecimal cleanPricePer100,
        List<CashFlowPresentValue> cashFlowPresentValues
) {
    public BondPricingResult {
        Objects.requireNonNull(isin, "isin must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        Objects.requireNonNull(settlementDate, "settlementDate must not be null");
        Objects.requireNonNull(marketYield, "marketYield must not be null");
        Objects.requireNonNull(compoundingConvention, "compoundingConvention must not be null");
        Objects.requireNonNull(dirtyPrice, "dirtyPrice must not be null");
        Objects.requireNonNull(accruedInterest, "accruedInterest must not be null");
        Objects.requireNonNull(cleanPrice, "cleanPrice must not be null");
        Objects.requireNonNull(dirtyPricePer100, "dirtyPricePer100 must not be null");
        Objects.requireNonNull(accruedInterestPer100, "accruedInterestPer100 must not be null");
        Objects.requireNonNull(cleanPricePer100, "cleanPricePer100 must not be null");
        cashFlowPresentValues = cashFlowPresentValues == null
                ? List.of()
                : List.copyOf(cashFlowPresentValues);
    }
}
