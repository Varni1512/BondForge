package com.yubi.bondforge.core.daycount;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.time.temporal.ChronoUnit;

/**
 * Actual/Actual (ISDA) day-count convention.
 * Splits the accrual interval across calendar-year boundaries, dividing days in each
 * leap year by 366 and days in each non-leap year by 365.
 */
public final class ActActIsdaDayCount implements DayCountCalculator {

    private static final BigDecimal DAYS_365 = BigDecimal.valueOf(365);
    private static final BigDecimal DAYS_366 = BigDecimal.valueOf(366);

    @Override
    public BigDecimal yearFraction(LocalDate startDate, LocalDate endDate, DayCountContext context) {
        DayCountCalculator.validateDateRange(startDate, endDate);
        if (startDate.equals(endDate)) {
            return BigDecimal.ZERO;
        }

        int startYear = startDate.getYear();
        int endYear = endDate.getYear();
        if (startYear == endYear) {
            long days = ChronoUnit.DAYS.between(startDate, endDate);
            return BigDecimal.valueOf(days).divide(yearBasis(startYear), MC);
        }

        BigDecimal total = BigDecimal.ZERO;

        LocalDate firstBoundary = LocalDate.of(startYear + 1, 1, 1);
        long firstDays = ChronoUnit.DAYS.between(startDate, firstBoundary);
        total = total.add(BigDecimal.valueOf(firstDays).divide(yearBasis(startYear), MC), MC);

        int fullYears = endYear - startYear - 1;
        if (fullYears > 0) {
            total = total.add(BigDecimal.valueOf(fullYears), MC);
        }

        LocalDate lastBoundary = LocalDate.of(endYear, 1, 1);
        long lastDays = ChronoUnit.DAYS.between(lastBoundary, endDate);
        if (lastDays > 0) {
            total = total.add(BigDecimal.valueOf(lastDays).divide(yearBasis(endYear), MC), MC);
        }

        return total;
    }

    private static BigDecimal yearBasis(int year) {
        return Year.isLeap(year) ? DAYS_366 : DAYS_365;
    }
}
