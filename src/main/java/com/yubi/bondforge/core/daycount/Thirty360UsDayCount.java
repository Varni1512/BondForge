package com.yubi.bondforge.core.daycount;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;

/**
 * 30/360 US (Bond Basis / NASD — ISDA 2006 Section 4.16(f)) including full February EOM rules.
 */
public final class Thirty360UsDayCount implements DayCountCalculator {

    private static final BigDecimal BASIS = BigDecimal.valueOf(360);

    @Override
    public BigDecimal yearFraction(LocalDate startDate, LocalDate endDate, DayCountContext context) {
        DayCountCalculator.validateDateRange(startDate, endDate);
        if (startDate.equals(endDate)) {
            return BigDecimal.ZERO;
        }

        int y1 = startDate.getYear();
        int m1 = startDate.getMonthValue();
        int d1 = startDate.getDayOfMonth();

        int y2 = endDate.getYear();
        int m2 = endDate.getMonthValue();
        int d2 = endDate.getDayOfMonth();

        boolean d1LastFeb = isLastDayOfFebruary(startDate);
        boolean d2LastFeb = isLastDayOfFebruary(endDate);

        if (d1LastFeb && d2LastFeb) {
            d2 = 30;
        }
        if (d1LastFeb) {
            d1 = 30;
        }
        if (d2 == 31 && d1 >= 30) {
            d2 = 30;
        }
        if (d1 == 31) {
            d1 = 30;
        }

        long numerator = 360L * (y2 - y1) + 30L * (m2 - m1) + (d2 - d1);
        return BigDecimal.valueOf(numerator).divide(BASIS, MC);
    }

    private static boolean isLastDayOfFebruary(LocalDate date) {
        return date.getMonth() == Month.FEBRUARY && date.getDayOfMonth() == date.lengthOfMonth();
    }
}
