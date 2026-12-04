package com.yubi.bondforge.core.daycount;

import com.yubi.bondforge.core.validation.BondValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Actual/Actual (ICMA Rule 251) day-count convention.
 * Requires a {@link DayCountContext} with a positive coupon frequency and ordered,
 * contiguous notional {@link ReferencePeriod}s covering {@code [startDate, endDate)}.
 * Supports regular periods, short stubs, and multi-period initial/final long stubs.
 */
public final class ActActIcmaDayCount implements DayCountCalculator {

    @Override
    public BigDecimal yearFraction(LocalDate startDate, LocalDate endDate, DayCountContext context) {
        DayCountCalculator.validateDateRange(startDate, endDate);
        validateContext(context);

        if (startDate.equals(endDate)) {
            return BigDecimal.ZERO;
        }

        int frequency = context.frequency().getPeriodsPerYear();
        List<ReferencePeriod> refs = context.referencePeriods();

        long totalDays = ChronoUnit.DAYS.between(startDate, endDate);
        long coveredDays = 0;
        BigDecimal totalFraction = BigDecimal.ZERO;

        for (ReferencePeriod ref : refs) {
            LocalDate overlapStart = startDate.isAfter(ref.start()) ? startDate : ref.start();
            LocalDate overlapEnd = endDate.isBefore(ref.end()) ? endDate : ref.end();
            if (overlapEnd.isAfter(overlapStart)) {
                long overlap = ChronoUnit.DAYS.between(overlapStart, overlapEnd);
                long refDays = ChronoUnit.DAYS.between(ref.start(), ref.end());
                BigDecimal denom = BigDecimal.valueOf(frequency)
                        .multiply(BigDecimal.valueOf(refDays), MC);
                totalFraction = totalFraction.add(
                        BigDecimal.valueOf(overlap).divide(denom, MC), MC);
                coveredDays += overlap;
            }
        }

        if (coveredDays != totalDays) {
            throw new BondValidationException(
                    "ACT/ACT ICMA reference periods do not fully cover [" + startDate + ", " + endDate
                            + "): covered " + coveredDays + " of " + totalDays + " days");
        }

        return totalFraction;
    }

    private static void validateContext(DayCountContext context) {
        if (context == null || context.frequency() == null) {
            throw new BondValidationException(
                    "ACT/ACT ICMA requires a DayCountContext with a non-null CouponFrequency");
        }
        if (context.frequency().isZeroCoupon() || context.frequency().getPeriodsPerYear() <= 0) {
            throw new BondValidationException(
                    "ACT/ACT ICMA requires a positive coupon frequency, got: " + context.frequency());
        }
        List<ReferencePeriod> refs = context.referencePeriods();
        if (refs == null || refs.isEmpty()) {
            throw new BondValidationException(
                    "ACT/ACT ICMA requires at least one ReferencePeriod");
        }
        for (int i = 1; i < refs.size(); i++) {
            ReferencePeriod prev = refs.get(i - 1);
            ReferencePeriod curr = refs.get(i);
            if (!prev.end().equals(curr.start())) {
                throw new BondValidationException(
                        "ACT/ACT ICMA reference periods must be contiguous and ordered: "
                                + prev + " followed by " + curr);
            }
        }
    }
}
