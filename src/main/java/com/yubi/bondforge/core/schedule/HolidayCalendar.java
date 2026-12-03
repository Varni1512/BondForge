package com.yubi.bondforge.core.schedule;

import com.yubi.bondforge.core.validation.BondValidationException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

/**
 * Determines whether a calendar date is a valid settlement business day.
 */
public interface HolidayCalendar {

    boolean isHoliday(LocalDate date);

    default boolean isBusinessDay(LocalDate date) {
        if (date == null) {
            throw new BondValidationException("Date must not be null");
        }
        DayOfWeek dow = date.getDayOfWeek();
        if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
            return false;
        }
        return !isHoliday(date);
    }

    /**
     * Returns a calendar that treats only Saturdays and Sundays as non-business days.
     */
    static HolidayCalendar weekendOnly() {
        return date -> false;
    }

    /**
     * Returns an immutable calendar treating Saturdays, Sundays, and the given dates as non-business days.
     */
    static HolidayCalendar of(Set<LocalDate> holidays) {
        if (holidays == null) {
            throw new BondValidationException("holidays set must not be null");
        }
        Set<LocalDate> immutableHolidays = Set.copyOf(holidays);
        return immutableHolidays::contains;
    }
}
