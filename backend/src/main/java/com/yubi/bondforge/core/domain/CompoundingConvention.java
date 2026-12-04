package com.yubi.bondforge.core.domain;

/**
 * Yield compounding convention used to convert annualized market yield into discount factors.
 */
public enum CompoundingConvention {
    /**
     * Periodic discrete compounding at {@code m} periods per year: {@code (1 + y / m)^(-m * tau)}.
     */
    PERIODIC,

    /**
     * Annual effective compounding: {@code (1 + y)^(-tau)}.
     */
    ANNUAL,

    /**
     * Continuous compounding: {@code exp(-y * tau)}.
     */
    CONTINUOUS
}
