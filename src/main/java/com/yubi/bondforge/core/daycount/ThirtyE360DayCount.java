package com.yubi.bondforge.core.daycount;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 30E/360 (Eurobond Basis — ISDA 2006 Section 4.16(g)): caps both start and end day-of-month at 30.
 */
public final class ThirtyE360DayCount implements DayCountCalculator {

    private static final BigDecimal BASIS = BigDecimal.valueOf(360);

    @Override
    public BigDecimal yearFraction(LocalDate startDate, LocalDate endDate, DayCountContext context) {
        DayCountCalculator.validateDateRange(startDate, endDate);
        if (startDate.equals(endDate)) {
            return BigDecimal.ZERO;
        }

        int y1 = startDate.getYear();
        int m1 = startDate.getMonthValue();
        int d1 = Math.min(startDate.getDayOfMonth(), 30);

        int y2 = endDate.getYear();
        int m2 = endDate.getMonthValue();
        int d2 = Math.min(endDate.getDayOfMonth(), 30);

        long numerator = 360L * (y2 - y1) + 30L * (m2 - m1) + (d2 - d1);
        return BigDecimal.valueOf(numerator).divide(BASIS, MC);
    }
}
