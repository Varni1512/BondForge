package com.yubi.bondforge.core.domain;

/**
 * Coupon payment frequencies per annum.
 */
public enum CouponFrequency {
    ANNUAL(1, 12),
    SEMI_ANNUAL(2, 6),
    QUARTERLY(4, 3),
    MONTHLY(12, 1),
    ZERO_COUPON(0, 0);

    private final int periodsPerYear;
    private final int monthsPerPeriod;

    CouponFrequency(int periodsPerYear, int monthsPerPeriod) {
        this.periodsPerYear = periodsPerYear;
        this.monthsPerPeriod = monthsPerPeriod;
    }

    public int getPeriodsPerYear() {
        return periodsPerYear;
    }

    public int getMonthsPerPeriod() {
        return monthsPerPeriod;
    }

    public boolean isZeroCoupon() {
        return this == ZERO_COUPON;
    }
}
