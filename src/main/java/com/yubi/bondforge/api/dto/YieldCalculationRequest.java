package com.yubi.bondforge.api.dto;

import com.yubi.bondforge.core.domain.CompoundingConvention;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record YieldCalculationRequest(
        @NotNull @Valid BondTermSheetRequest bond,
        @NotNull LocalDate settlementDate,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal targetPrice,
        PriceType priceType,
        Integer compoundingFrequency,
        CompoundingConvention compoundingConvention,
        @Valid ScheduleOptionsRequest scheduleOptions,
        Boolean persist
) {
    public YieldCalculationRequest(
            BondTermSheetRequest bond,
            LocalDate settlementDate,
            BigDecimal targetPrice,
            PriceType priceType,
            Integer compoundingFrequency,
            CompoundingConvention compoundingConvention,
            ScheduleOptionsRequest scheduleOptions
    ) {
        this(bond, settlementDate, targetPrice, priceType, compoundingFrequency, compoundingConvention, scheduleOptions, false);
    }

    public enum PriceType {
        CLEAN,
        DIRTY
    }
}
