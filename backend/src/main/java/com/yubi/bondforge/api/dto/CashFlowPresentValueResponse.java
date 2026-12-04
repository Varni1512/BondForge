package com.yubi.bondforge.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CashFlowPresentValueResponse(
        int periodIndex,
        LocalDate accrualStartDate,
        LocalDate accrualEndDate,
        LocalDate paymentDate,
        BigDecimal couponAmount,
        BigDecimal principalAmount,
        BigDecimal totalAmount,
        BigDecimal yearFraction,
        boolean stub,
        BigDecimal yearFractionFromSettle,
        BigDecimal discountFactor,
        BigDecimal presentValue
) {
}
