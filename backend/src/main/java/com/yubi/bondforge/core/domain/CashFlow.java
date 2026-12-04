package com.yubi.bondforge.core.domain;

import com.yubi.bondforge.core.daycount.ReferencePeriod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Represents a single scheduled cash flow in a bond's payment schedule.
 *
 * @param periodIndex      1-based period index
 * @param accrualStartDate Unadjusted start of the coupon accrual period
 * @param accrualEndDate   Unadjusted end of the coupon accrual period
 * @param paymentDate      Business-day-adjusted cash settlement date
 * @param couponAmount     Coupon cash flow amount
 * @param principalAmount  Principal redemption amount (non-zero at maturity)
 * @param totalAmount      Total cash flow (couponAmount + principalAmount)
 * @param yearFraction     Day-count year fraction for this accrual period
 * @param stub             True if this period is an irregular short or long stub
 * @param referencePeriods Contiguous notional reference periods used for ICMA day-count calculations
 */
public record CashFlow(
        int periodIndex,
        LocalDate accrualStartDate,
        LocalDate accrualEndDate,
        LocalDate paymentDate,
        BigDecimal couponAmount,
        BigDecimal principalAmount,
        BigDecimal totalAmount,
        BigDecimal yearFraction,
        boolean stub,
        List<ReferencePeriod> referencePeriods
) {
    public CashFlow {
        Objects.requireNonNull(accrualStartDate, "accrualStartDate must not be null");
        Objects.requireNonNull(accrualEndDate, "accrualEndDate must not be null");
        Objects.requireNonNull(paymentDate, "paymentDate must not be null");
        Objects.requireNonNull(couponAmount, "couponAmount must not be null");
        Objects.requireNonNull(principalAmount, "principalAmount must not be null");
        Objects.requireNonNull(totalAmount, "totalAmount must not be null");
        Objects.requireNonNull(yearFraction, "yearFraction must not be null");
        referencePeriods = referencePeriods == null ? List.of() : List.copyOf(referencePeriods);
    }
}
