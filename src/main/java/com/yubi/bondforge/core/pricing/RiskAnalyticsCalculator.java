package com.yubi.bondforge.core.pricing;

import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BondPricingResult;
import com.yubi.bondforge.core.domain.BondRiskMetrics;
import com.yubi.bondforge.core.domain.CashFlowPresentValue;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import com.yubi.bondforge.core.schedule.HolidayCalendar;
import com.yubi.bondforge.core.schedule.ScheduleDirection;
import com.yubi.bondforge.core.validation.BondValidationException;

import java.math.BigDecimal;
import java.math.MathContext;

/**
 * Computes Macaulay duration, modified duration, convexity, and DV01 consistently
 * with {@link BondPricer} and the selected {@link CompoundingConvention}.
 */
public final class RiskAnalyticsCalculator {

    private static final MathContext MC = BigDecimalMath.MC;
    private static final BigDecimal ONE_BPS = new BigDecimal("0.0001");
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal TWO = BigDecimal.valueOf(2);

    private RiskAnalyticsCalculator() {
    }

    public static BondRiskMetrics calculate(Bond bond, MarketDataSnapshot marketData) {
        return calculate(bond, marketData, ScheduleDirection.BACKWARD, HolidayCalendar.weekendOnly());
    }

    public static BondRiskMetrics calculate(
            Bond bond,
            MarketDataSnapshot marketData,
            ScheduleDirection direction,
            HolidayCalendar calendar
    ) {
        BondPricingResult pricing = BondPricer.price(bond, marketData, direction, calendar);
        BigDecimal macaulay = macaulayDuration(pricing);
        BigDecimal modified = modifiedDuration(pricing, macaulay);
        BigDecimal conv = convexity(pricing);
        BigDecimal dv01 = computeDv01(bond, marketData, pricing, direction, calendar);
        BigDecimal dv01Per100 = dv01.multiply(ONE_HUNDRED, MC).divide(bond.faceValue(), MC);
        return new BondRiskMetrics(macaulay, modified, conv, dv01, dv01Per100);
    }

    /**
     * Computes Macaulay duration in years from an existing {@link BondPricingResult}.
     */
    public static BigDecimal macaulayDuration(BondPricingResult pricing) {
        validatePositiveDirtyPrice(pricing);
        BigDecimal weightedTime = BigDecimal.ZERO;
        for (CashFlowPresentValue pv : pricing.cashFlowPresentValues()) {
            weightedTime = weightedTime.add(
                    pv.yearFractionFromSettle().multiply(pv.presentValue(), MC), MC);
        }
        return weightedTime.divide(pricing.dirtyPrice(), MC);
    }

    /**
     * Computes modified duration consistent with {@link BondPricingResult#compoundingConvention()}.
     */
    public static BigDecimal modifiedDuration(BondPricingResult pricing) {
        return modifiedDuration(pricing, macaulayDuration(pricing));
    }

    static BigDecimal modifiedDuration(BondPricingResult pricing, BigDecimal macaulayDuration) {
        CompoundingConvention convention = pricing.compoundingConvention();
        if (convention == CompoundingConvention.CONTINUOUS) {
            return macaulayDuration;
        }
        int freq = convention == CompoundingConvention.ANNUAL
                ? 1
                : pricing.effectiveCompoundingFrequency();
        BigDecimal factor = BigDecimal.ONE.add(
                pricing.marketYield().divide(BigDecimal.valueOf(freq), MC), MC);
        return macaulayDuration.divide(factor, MC);
    }

    /**
     * Computes convexity in years squared consistent with {@link BondPricingResult#compoundingConvention()}.
     */
    public static BigDecimal convexity(BondPricingResult pricing) {
        validatePositiveDirtyPrice(pricing);
        CompoundingConvention convention = pricing.compoundingConvention();
        BigDecimal dirty = pricing.dirtyPrice();

        if (convention == CompoundingConvention.CONTINUOUS) {
            BigDecimal sum = BigDecimal.ZERO;
            for (CashFlowPresentValue pv : pricing.cashFlowPresentValues()) {
                BigDecimal tau = pv.yearFractionFromSettle();
                sum = sum.add(tau.multiply(tau, MC).multiply(pv.presentValue(), MC), MC);
            }
            return sum.divide(dirty, MC);
        }

        int freq = convention == CompoundingConvention.ANNUAL
                ? 1
                : pricing.effectiveCompoundingFrequency();
        BigDecimal freqBd = BigDecimal.valueOf(freq);
        BigDecimal invFreq = BigDecimal.ONE.divide(freqBd, MC);
        BigDecimal factor = BigDecimal.ONE.add(pricing.marketYield().divide(freqBd, MC), MC);
        BigDecimal factorSq = factor.multiply(factor, MC);

        BigDecimal sum = BigDecimal.ZERO;
        for (CashFlowPresentValue pv : pricing.cashFlowPresentValues()) {
            BigDecimal tau = pv.yearFractionFromSettle();
            BigDecimal term = tau.multiply(tau.add(invFreq, MC), MC);
            sum = sum.add(term.multiply(pv.presentValue(), MC), MC);
        }
        return sum.divide(dirty.multiply(factorSq, MC), MC);
    }

    private static BigDecimal computeDv01(
            Bond bond,
            MarketDataSnapshot marketData,
            BondPricingResult basePricing,
            ScheduleDirection direction,
            HolidayCalendar calendar
    ) {
        BigDecimal baseYield = marketData.marketYield();
        BigDecimal yieldDown = baseYield.subtract(ONE_BPS, MC);
        BigDecimal yieldUp = baseYield.add(ONE_BPS, MC);

        MarketDataSnapshot upSnapshot = new MarketDataSnapshot(
                marketData.settlementDate(),
                yieldUp,
                marketData.compoundingFrequency(),
                marketData.compoundingConvention());
        BigDecimal pUp = BondPricer.price(bond, upSnapshot, direction, calendar).dirtyPrice();

        if (isYieldInDomain(yieldDown, basePricing.compoundingConvention(), basePricing.effectiveCompoundingFrequency())) {
            MarketDataSnapshot downSnapshot = new MarketDataSnapshot(
                    marketData.settlementDate(),
                    yieldDown,
                    marketData.compoundingFrequency(),
                    marketData.compoundingConvention());
            BigDecimal pDown = BondPricer.price(bond, downSnapshot, direction, calendar).dirtyPrice();
            return pDown.subtract(pUp, MC).divide(TWO, MC);
        }

        // One-sided forward difference fallback when y - 1bp crosses PERIODIC/ANNUAL lower domain boundary
        return basePricing.dirtyPrice().subtract(pUp, MC);
    }

    private static boolean isYieldInDomain(
            BigDecimal yield,
            CompoundingConvention convention,
            Integer effectiveFreq
    ) {
        if (convention == CompoundingConvention.CONTINUOUS) {
            return true;
        }
        int freq = convention == CompoundingConvention.ANNUAL ? 1 : effectiveFreq;
        BigDecimal factor = BigDecimal.ONE.add(yield.divide(BigDecimal.valueOf(freq), MC), MC);
        return factor.compareTo(BigDecimal.ZERO) > 0;
    }

    private static void validatePositiveDirtyPrice(BondPricingResult pricing) {
        if (pricing == null) {
            throw new BondValidationException("BondPricingResult must not be null");
        }
        if (pricing.dirtyPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BondValidationException(
                    "Duration and convexity require strictly positive dirtyPrice, got: " + pricing.dirtyPrice());
        }
    }
}
