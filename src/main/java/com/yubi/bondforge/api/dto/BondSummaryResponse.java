package com.yubi.bondforge.api.dto;

import com.yubi.bondforge.core.domain.BusinessDayConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record BondSummaryResponse(
        Long id,
        String isin,
        BigDecimal faceValue,
        BigDecimal couponRate,
        LocalDate issueDate,
        LocalDate maturityDate,
        LocalDate firstCouponDate,
        LocalDate penultimateCouponDate,
        CouponFrequency couponFrequency,
        DayCountConvention dayCountConvention,
        BusinessDayConvention businessDayConvention,
        boolean endOfMonth,
        String currency,
        Instant createdAt
) {
}
