package com.yubi.bondforge.core.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Immutable fixed-income interest-rate risk analytics derived from a {@link BondPricingResult}.
 *
 * @param macaulayDuration Macaulay duration in years (PV-weighted average time using dirty price)
 * @param modifiedDuration Modified duration in years, consistent with the compounding convention
 * @param convexity        Convexity in years squared, consistent with the compounding convention
 * @param dv01             Positive monetary price sensitivity (price increase per 1bp yield drop)
 * @param dv01Per100       DV01 normalized per 100 of bond face value
 */
public record BondRiskMetrics(
        BigDecimal macaulayDuration,
        BigDecimal modifiedDuration,
        BigDecimal convexity,
        BigDecimal dv01,
        BigDecimal dv01Per100
) {
    public BondRiskMetrics {
        Objects.requireNonNull(macaulayDuration, "macaulayDuration must not be null");
        Objects.requireNonNull(modifiedDuration, "modifiedDuration must not be null");
        Objects.requireNonNull(convexity, "convexity must not be null");
        Objects.requireNonNull(dv01, "dv01 must not be null");
        Objects.requireNonNull(dv01Per100, "dv01Per100 must not be null");
    }
}
