package com.yubi.bondforge.core.daycount;

import com.yubi.bondforge.core.validation.BondValidationException;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;

/**
 * Strategy interface for deterministic fixed-income day-count fraction calculations.
 * All arithmetic uses {@link MathContext#DECIMAL128} without arbitrary intermediate rounding.
 */
public interface DayCountCalculator {

    MathContext MC = MathContext.DECIMAL128;

    /**
     * Computes the year fraction for {@code [startDate, endDate)} using optional schedule context.
     */
    BigDecimal yearFraction(LocalDate startDate, LocalDate endDate, DayCountContext context);

    /**
     * Computes the year fraction for {@code [startDate, endDate)} without schedule context.
     */
    default BigDecimal yearFraction(LocalDate startDate, LocalDate endDate) {
        return yearFraction(startDate, endDate, DayCountContext.empty());
    }

    /**
     * Validates date ordering and non-nullity consistently across all implementations.
     */
    static void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new BondValidationException("startDate and endDate must not be null");
        }
        if (endDate.isBefore(startDate)) {
            throw new BondValidationException(
                    "endDate (" + endDate + ") must not be before startDate (" + startDate + ")");
        }
    }
}
