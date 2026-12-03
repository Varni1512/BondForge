package com.yubi.bondforge.core.schedule;

import com.yubi.bondforge.core.domain.BusinessDayConvention;
import com.yubi.bondforge.core.validation.BondValidationException;

import java.time.LocalDate;

/**
 * Adjusts payment dates according to a {@link BusinessDayConvention} and {@link HolidayCalendar}.
 */
public final class BusinessDayAdjuster {

    /**
     * Maximum number of calendar days searched forward or backward when locating a business day.
     */
    public static final int MAX_SEARCH_DAYS = 3660;

    private BusinessDayAdjuster() {
    }

    public static LocalDate adjust(
            LocalDate date,
            BusinessDayConvention convention,
            HolidayCalendar calendar
    ) {
        if (date == null) {
            throw new BondValidationException("date must not be null");
        }
        if (convention == null) {
            throw new BondValidationException("businessDayConvention must not be null");
        }
        if (calendar == null) {
            throw new BondValidationException("holidayCalendar must not be null");
        }

        if (convention == BusinessDayConvention.UNADJUSTED || calendar.isBusinessDay(date)) {
            return date;
        }

        return switch (convention) {
            case UNADJUSTED -> date;
            case FOLLOWING -> nextBusinessDay(date, calendar);
            case PRECEDING -> previousBusinessDay(date, calendar);
            case MODIFIED_FOLLOWING -> {
                LocalDate following = nextBusinessDay(date, calendar);
                yield following.getMonth() == date.getMonth()
                        ? following
                        : previousBusinessDay(date, calendar);
            }
        };
    }

    private static LocalDate nextBusinessDay(LocalDate date, HolidayCalendar calendar) {
        LocalDate current = date;
        for (int days = 0; days < MAX_SEARCH_DAYS; days++) {
            if (calendar.isBusinessDay(current)) {
                return current;
            }
            current = current.plusDays(1);
        }
        throw new BondValidationException(
                "No business day found within " + MAX_SEARCH_DAYS + " days forward of " + date);
    }

    private static LocalDate previousBusinessDay(LocalDate date, HolidayCalendar calendar) {
        LocalDate current = date;
        for (int days = 0; days < MAX_SEARCH_DAYS; days++) {
            if (calendar.isBusinessDay(current)) {
                return current;
            }
            current = current.minusDays(1);
        }
        throw new BondValidationException(
                "No business day found within " + MAX_SEARCH_DAYS + " days backward of " + date);
    }
}
