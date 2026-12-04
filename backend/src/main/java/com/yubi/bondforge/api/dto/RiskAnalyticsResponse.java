package com.yubi.bondforge.api.dto;

import com.yubi.bondforge.core.domain.CompoundingConvention;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RiskAnalyticsResponse(
        String isin,
        String currency,
        LocalDate settlementDate,
        BigDecimal marketYield,
        CompoundingConvention compoundingConvention,
        Integer effectiveCompoundingFrequency,
        BigDecimal dirtyPrice,
        BigDecimal cleanPrice,
        BigDecimal accruedInterest,
        BigDecimal macaulayDuration,
        BigDecimal modifiedDuration,
        BigDecimal convexity,
        BigDecimal dv01,
        BigDecimal dv01Per100
) {
}
