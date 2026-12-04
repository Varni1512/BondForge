package com.yubi.bondforge.api.dto;

import com.yubi.bondforge.core.domain.CompoundingConvention;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record YieldHistoryResponse(
        Long id,
        Long bondId,
        String isin,
        LocalDate settlementDate,
        BigDecimal targetPrice,
        String priceType,
        CompoundingConvention compoundingConvention,
        Integer compoundingFrequency,
        BigDecimal yieldToMaturity,
        Instant createdAt
) {
}
