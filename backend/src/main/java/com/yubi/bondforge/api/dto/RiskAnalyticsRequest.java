package com.yubi.bondforge.api.dto;

import com.yubi.bondforge.core.domain.CompoundingConvention;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RiskAnalyticsRequest(
        @NotNull @Valid BondTermSheetRequest bond,
        @NotNull LocalDate settlementDate,
        @NotNull BigDecimal marketYield,
        Integer compoundingFrequency,
        CompoundingConvention compoundingConvention,
        @Valid ScheduleOptionsRequest scheduleOptions,
        Boolean persist
) {
    public RiskAnalyticsRequest(
            BondTermSheetRequest bond,
            LocalDate settlementDate,
            BigDecimal marketYield,
            Integer compoundingFrequency,
            CompoundingConvention compoundingConvention,
            ScheduleOptionsRequest scheduleOptions
    ) {
        this(bond, settlementDate, marketYield, compoundingFrequency, compoundingConvention, scheduleOptions, false);
    }
}
