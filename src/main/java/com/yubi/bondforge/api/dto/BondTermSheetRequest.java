package com.yubi.bondforge.api.dto;

import com.yubi.bondforge.core.domain.BusinessDayConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BondTermSheetRequest(
        @NotBlank String isin,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal faceValue,
        @NotNull BigDecimal couponRate,
        @NotNull LocalDate issueDate,
        @NotNull LocalDate maturityDate,
        LocalDate firstCouponDate,
        LocalDate penultimateCouponDate,
        @NotNull CouponFrequency couponFrequency,
        @NotNull DayCountConvention dayCountConvention,
        BusinessDayConvention businessDayConvention,
        Boolean endOfMonth,
        String currency
) {
}
