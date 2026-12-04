package com.yubi.bondforge.core.daycount;

import com.yubi.bondforge.core.domain.CouponFrequency;

import java.util.List;

/**
 * Contextual schedule metadata required by period-aware day-count conventions such as ACT/ACT ICMA.
 *
 * @param frequency        Coupon payment frequency (must be positive for ACT/ACT ICMA)
 * @param referencePeriods Ordered list of contiguous notional reference coupon periods covering
 *                         the accrual interval (1 period for regular/short-stub, >= 2 for long-stub)
 */
public record DayCountContext(
        CouponFrequency frequency,
        List<ReferencePeriod> referencePeriods
) {
    private static final DayCountContext EMPTY = new DayCountContext(null, List.of());

    public DayCountContext {
        referencePeriods = referencePeriods == null ? List.of() : List.copyOf(referencePeriods);
    }

    public static DayCountContext empty() {
        return EMPTY;
    }

    public static DayCountContext of(CouponFrequency frequency, ReferencePeriod referencePeriod) {
        return new DayCountContext(frequency, referencePeriod == null ? List.of() : List.of(referencePeriod));
    }

    public static DayCountContext of(CouponFrequency frequency, List<ReferencePeriod> referencePeriods) {
        return new DayCountContext(frequency, referencePeriods);
    }
}
