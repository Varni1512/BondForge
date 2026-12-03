package com.yubi.bondforge.core.daycount;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Actual/365 Fixed day-count convention: {@code actualDays(start, end) / 365}.
 */
public final class Act365FixedDayCount implements DayCountCalculator {

    private static final BigDecimal BASIS = BigDecimal.valueOf(365);

    @Override
    public BigDecimal yearFraction(LocalDate startDate, LocalDate endDate, DayCountContext context) {
        DayCountCalculator.validateDateRange(startDate, endDate);
        if (startDate.equals(endDate)) {
            return BigDecimal.ZERO;
        }
        long days = ChronoUnit.DAYS.between(startDate, endDate);
        return BigDecimal.valueOf(days).divide(BASIS, MC);
    }
}
