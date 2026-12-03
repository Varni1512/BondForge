package com.yubi.bondforge.core.daycount;

import com.yubi.bondforge.core.validation.BondValidationException;

import java.time.LocalDate;

/**
 * Immutable notional or actual coupon reference period {@code [start, end)} used by
 * {@link ActActIcmaDayCount}.
 */
public record ReferencePeriod(LocalDate start, LocalDate end) {

    public ReferencePeriod {
        if (start == null || end == null) {
            throw new BondValidationException("ReferencePeriod start and end must not be null");
        }
        if (!start.isBefore(end)) {
            throw new BondValidationException(
                    "ReferencePeriod start (" + start + ") must be strictly before end (" + end + ")");
        }
    }
}
