package com.yubi.bondforge.core.daycount;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Actual/360 day-count convention: {@code actualDays(start, end) / 360}.
 */
public final class Act360DayCount implements DayCountCalculator {

    private static final BigDecimal BASIS = BigDecimal.valueOf(360);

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
