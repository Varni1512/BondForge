package com.yubi.bondforge.core.domain;

/**
 * Business day adjustment conventions applied to coupon payment dates.
 */
public enum BusinessDayConvention {
    /**
     * Payment dates are not adjusted for weekends.
     */
    UNADJUSTED,

    /**
     * Weekend dates roll forward to the next Monday.
     */
    FOLLOWING,

    /**
     * Weekend dates roll forward to Monday unless that crosses a month boundary,
     * in which case they roll backward to Friday.
     */
    MODIFIED_FOLLOWING,

    /**
     * Weekend dates roll backward to the preceding Friday.
     */
    PRECEDING
}
