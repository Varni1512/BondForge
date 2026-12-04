package com.yubi.bondforge.core.daycount;

import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.validation.BondValidationException;

import java.util.EnumMap;
import java.util.Map;

/**
 * Registry resolving {@link DayCountConvention} domain values to stateless {@link DayCountCalculator} strategies.
 */
public final class DayCountCalculators {

    private static final Map<DayCountConvention, DayCountCalculator> REGISTRY =
            new EnumMap<>(DayCountConvention.class);

    static {
        REGISTRY.put(DayCountConvention.ACT_ACT_ICMA, new ActActIcmaDayCount());
        REGISTRY.put(DayCountConvention.ACT_ACT_ISDA, new ActActIsdaDayCount());
        REGISTRY.put(DayCountConvention.ACT_360, new Act360DayCount());
        REGISTRY.put(DayCountConvention.ACT_365_FIXED, new Act365FixedDayCount());
        REGISTRY.put(DayCountConvention.THIRTY_360_US, new Thirty360UsDayCount());
        REGISTRY.put(DayCountConvention.THIRTY_E_360, new ThirtyE360DayCount());
    }

    private DayCountCalculators() {
    }

    public static DayCountCalculator forConvention(DayCountConvention convention) {
        if (convention == null) {
            throw new BondValidationException("DayCountConvention must not be null");
        }
        DayCountCalculator calculator = REGISTRY.get(convention);
        if (calculator == null) {
            throw new BondValidationException("Unsupported DayCountConvention: " + convention);
        }
        return calculator;
    }
}
