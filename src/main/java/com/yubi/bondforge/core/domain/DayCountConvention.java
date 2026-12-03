package com.yubi.bondforge.core.domain;

/**
 * Supported fixed-income day-count conventions for accrual and discounting calculations.
 */
public enum DayCountConvention {
    /**
     * Actual/Actual (ICMA) — standard for US Treasury notes/bonds and Eurobonds.
     */
    ACT_ACT_ICMA,

    /**
     * Actual/Actual (ISDA) — splits intervals across calendar years (366 in leap years, 365 otherwise).
     */
    ACT_ACT_ISDA,

    /**
     * Actual/360 — standard for money market instruments and floating-rate notes.
     */
    ACT_360,

    /**
     * Actual/365 Fixed — standard for UK Gilts and many sovereign/corporate markets.
     */
    ACT_365_FIXED,

    /**
     * 30/360 US (Bond Basis / NASD) — standard for US corporate, agency, and municipal bonds.
     */
    THIRTY_360_US,

    /**
     * 30E/360 (Eurobond Basis / ISDA) — caps both start and end day-of-month at 30.
     */
    THIRTY_E_360
}
