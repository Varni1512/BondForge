package com.yubi.bondforge.api.dto;

import com.yubi.bondforge.core.domain.CompoundingConvention;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record BondPriceResponse(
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
        List<CashFlowPresentValueResponse> cashFlowPresentValues
) {
}
