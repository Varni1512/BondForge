package com.yubi.bondforge.api.dto;

import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.schedule.ScheduleDirection;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record PricingHistoryResponse(
        Long id,
        Long bondId,
        String isin,
        String currency,
        LocalDate settlementDate,
        BigDecimal marketYield,
        CompoundingConvention compoundingConvention,
        Integer effectiveCompoundingFrequency,
        ScheduleDirection scheduleDirection,
        BigDecimal dirtyPrice,
        BigDecimal accruedInterest,
        BigDecimal cleanPrice,
        BigDecimal dirtyPricePer100,
        BigDecimal accruedInterestPer100,
        BigDecimal cleanPricePer100,
        int cashFlowCount,
        Instant createdAt
) {
}
