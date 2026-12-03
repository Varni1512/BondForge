package com.yubi.bondforge.core.schedule;

import com.yubi.bondforge.core.domain.BusinessDayConvention;
import com.yubi.bondforge.core.validation.BondValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BusinessDayAdjusterTest {

    @Test
    void adjustsWeekendsUnderAllConventions() {
        // 2025-11-30 is Sunday; 2025-12-01 is Monday (crosses month); 2025-11-28 is Friday
        LocalDate sundayMonthEnd = LocalDate.of(2025, 11, 30);
        HolidayCalendar weekendOnly = HolidayCalendar.weekendOnly();

        assertEquals(sundayMonthEnd,
                BusinessDayAdjuster.adjust(sundayMonthEnd, BusinessDayConvention.UNADJUSTED, weekendOnly));
        assertEquals(LocalDate.of(2025, 12, 1),
                BusinessDayAdjuster.adjust(sundayMonthEnd, BusinessDayConvention.FOLLOWING, weekendOnly));
        assertEquals(LocalDate.of(2025, 11, 28),
                BusinessDayAdjuster.adjust(sundayMonthEnd, BusinessDayConvention.MODIFIED_FOLLOWING, weekendOnly));
        assertEquals(LocalDate.of(2025, 11, 28),
                BusinessDayAdjuster.adjust(sundayMonthEnd, BusinessDayConvention.PRECEDING, weekendOnly));
    }

    @Test
    void handlesHolidayPlusWeekendChainsAcrossMonthEnd() {
        // 2025-05-31 is Saturday, 2025-06-01 is Sunday, 2025-06-02 is a market holiday
        // FOLLOWING rolls to Tue 2025-06-03
        // MODIFIED_FOLLOWING rolls backward to Fri 2025-05-30 (or Thu 2025-05-29 if Fri is also a holiday)
        LocalDate saturdayMonthEnd = LocalDate.of(2025, 5, 31);
        HolidayCalendar calendar = HolidayCalendar.of(Set.of(
                LocalDate.of(2025, 5, 30),
                LocalDate.of(2025, 6, 2)
        ));

        assertEquals(LocalDate.of(2025, 6, 3),
                BusinessDayAdjuster.adjust(saturdayMonthEnd, BusinessDayConvention.FOLLOWING, calendar));
        assertEquals(LocalDate.of(2025, 5, 29),
                BusinessDayAdjuster.adjust(saturdayMonthEnd, BusinessDayConvention.MODIFIED_FOLLOWING, calendar));
        assertEquals(LocalDate.of(2025, 5, 29),
                BusinessDayAdjuster.adjust(saturdayMonthEnd, BusinessDayConvention.PRECEDING, calendar));
    }

    @Test
    void rejectsNullArguments() {
        LocalDate d = LocalDate.of(2025, 6, 15);
        HolidayCalendar cal = HolidayCalendar.weekendOnly();

        assertThrows(BondValidationException.class,
                () -> BusinessDayAdjuster.adjust(null, BusinessDayConvention.FOLLOWING, cal));
        assertThrows(BondValidationException.class,
                () -> BusinessDayAdjuster.adjust(d, null, cal));
        assertThrows(BondValidationException.class,
                () -> BusinessDayAdjuster.adjust(d, BusinessDayConvention.FOLLOWING, null));
        assertThrows(BondValidationException.class, () -> HolidayCalendar.of(null));
    }

    @Test
    void holidayCalendarMakesDefensiveCopyOfCallerSet() {
        LocalDate holiday = LocalDate.of(2025, 7, 4); // Friday
        Set<LocalDate> mutable = new HashSet<>();
        mutable.add(holiday);

        HolidayCalendar calendar = HolidayCalendar.of(mutable);
        mutable.add(LocalDate.of(2025, 7, 7)); // Mutate caller's set after construction

        assertEquals(LocalDate.of(2025, 7, 7),
                BusinessDayAdjuster.adjust(holiday, BusinessDayConvention.FOLLOWING, calendar));
    }

    @Test
    void throwsBondValidationExceptionWhenNoBusinessDayExistsWithinSearchHorizon() {
        LocalDate d = LocalDate.of(2025, 6, 16);
        HolidayCalendar alwaysHoliday = date -> true;

        assertThrows(BondValidationException.class,
                () -> BusinessDayAdjuster.adjust(d, BusinessDayConvention.FOLLOWING, alwaysHoliday));
        assertThrows(BondValidationException.class,
                () -> BusinessDayAdjuster.adjust(d, BusinessDayConvention.PRECEDING, alwaysHoliday));
        assertThrows(BondValidationException.class,
                () -> BusinessDayAdjuster.adjust(d, BusinessDayConvention.MODIFIED_FOLLOWING, alwaysHoliday));
    }
}
