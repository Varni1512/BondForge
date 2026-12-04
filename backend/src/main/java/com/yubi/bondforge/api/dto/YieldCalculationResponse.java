package com.yubi.bondforge.api.dto;

import com.yubi.bondforge.api.dto.YieldCalculationRequest.PriceType;
import com.yubi.bondforge.core.domain.CompoundingConvention;

import java.math.BigDecimal;
import java.time.LocalDate;

public record YieldCalculationResponse(
        String isin,
        LocalDate settlementDate,
        BigDecimal targetPrice,
        PriceType priceType,
        CompoundingConvention compoundingConvention,
        Integer compoundingFrequency,
        BigDecimal yieldToMaturity
) {
}
