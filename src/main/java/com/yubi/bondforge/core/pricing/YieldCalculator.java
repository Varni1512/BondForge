package com.yubi.bondforge.core.pricing;

import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import com.yubi.bondforge.core.schedule.HolidayCalendar;
import com.yubi.bondforge.core.schedule.ScheduleDirection;
import com.yubi.bondforge.core.validation.BondValidationException;
import com.yubi.bondforge.core.validation.TermSheetValidator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;

/**
 * Solves annualized Yield to Maturity (YTM) from a target clean or dirty price by reusing
 * {@link BondPricer} with adaptive bracketing and safeguarded Newton-Raphson + bisection fallback.
 *
 * <h3>Existence, Uniqueness, &amp; Non-Monotonic Cash Flows</h3>
 * <p>For conventional non-negative cash-flow bonds, dirty price is strictly decreasing and maps
 * {@code (-m, +inf)} ({@code PERIODIC}), {@code (-1, +inf)} ({@code ANNUAL}), or {@code (-inf, +inf)}
 * ({@code CONTINUOUS}) onto {@code (0, +inf)}, guaranteeing a unique real YTM for any positive price.
 * For non-monotonic cash-flow structures (e.g., negative coupon rates), this solver locates a root
 * within its established bracket and does not guarantee enumeration of all possible roots.</p>
 */
public final class YieldCalculator {

    private static final MathContext MC = BigDecimalMath.MC;
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal BASE_PRICE_TOL = new BigDecimal("1E-12");
    private static final BigDecimal STRICT_PRICE_TOL = new BigDecimal("1E-14");
    private static final BigDecimal YIELD_STEP_TOL = new BigDecimal("1E-14");
    private static final BigDecimal BRACKET_TOL = new BigDecimal("1E-15");
    private static final BigDecimal DERIVATIVE_FLOOR = new BigDecimal("1E-18");
    private static final BigDecimal ASYMPTOTE_GUARD = new BigDecimal("1E-18");
    private static final BigDecimal MAX_UPPER_YIELD = new BigDecimal("1000");
    private static final BigDecimal MAX_SAFE_LOG_EXPONENT = new BigDecimal("9000");
    private static final int MAX_BRACKET_STEPS = 60;
    private static final int MAX_ITERATIONS = 100;

    private YieldCalculator() {
    }

    public static BigDecimal yieldFromCleanPrice(
            Bond bond,
            LocalDate settlementDate,
            BigDecimal targetCleanPrice,
            Integer compoundingFrequency,
            CompoundingConvention compoundingConvention
    ) {
        return solveYield(
                bond, settlementDate, targetCleanPrice, false,
                compoundingFrequency, compoundingConvention,
                ScheduleDirection.BACKWARD, HolidayCalendar.weekendOnly());
    }

    public static BigDecimal yieldFromDirtyPrice(
            Bond bond,
            LocalDate settlementDate,
            BigDecimal targetDirtyPrice,
            Integer compoundingFrequency,
            CompoundingConvention compoundingConvention
    ) {
        return solveYield(
                bond, settlementDate, targetDirtyPrice, true,
                compoundingFrequency, compoundingConvention,
                ScheduleDirection.BACKWARD, HolidayCalendar.weekendOnly());
    }

    public static BigDecimal yieldFromCleanPrice(
            Bond bond,
            LocalDate settlementDate,
            BigDecimal targetCleanPrice,
            Integer compoundingFrequency,
            CompoundingConvention compoundingConvention,
            ScheduleDirection direction,
            HolidayCalendar calendar
    ) {
        return solveYield(
                bond, settlementDate, targetCleanPrice, false,
                compoundingFrequency, compoundingConvention, direction, calendar);
    }

    public static BigDecimal yieldFromDirtyPrice(
            Bond bond,
            LocalDate settlementDate,
            BigDecimal targetDirtyPrice,
            Integer compoundingFrequency,
            CompoundingConvention compoundingConvention,
            ScheduleDirection direction,
            HolidayCalendar calendar
    ) {
        return solveYield(
                bond, settlementDate, targetDirtyPrice, true,
                compoundingFrequency, compoundingConvention, direction, calendar);
    }

    private static BigDecimal solveYield(
            Bond bond,
            LocalDate settlementDate,
            BigDecimal targetPrice,
            boolean isDirtyPrice,
            Integer compoundingFrequency,
            CompoundingConvention compoundingConvention,
            ScheduleDirection direction,
            HolidayCalendar calendar
    ) {
        if (targetPrice == null || targetPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BondValidationException("targetPrice must be strictly positive, got: " + targetPrice);
        }
        CompoundingConvention convention = compoundingConvention != null
                ? compoundingConvention
                : CompoundingConvention.PERIODIC;

        // Validate inputs and precompute invariant schedule, day-count fractions, and accrued interest once
        MarketDataSnapshot probeSnapshot = new MarketDataSnapshot(
                settlementDate, BigDecimal.ZERO, compoundingFrequency, convention);
        TermSheetValidator.validateForPricing(bond, probeSnapshot);
        Integer effectiveFreq = BondPricer.resolveEffectiveFrequency(bond, probeSnapshot, convention);
        BondPricer.PreparedPricing prepared = BondPricer.prepare(bond, settlementDate, direction, calendar);

        BigDecimal targetDirty = isDirtyPrice
                ? targetPrice
                : targetPrice.add(prepared.accruedInterest(), MC);
        if (targetDirty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BondValidationException("targetDirtyPrice must be strictly positive, got: " + targetDirty);
        }

        BigDecimal maxTau = prepared.maxTau();

        // Adaptive bracket establishment
        BigDecimal domainMin = switch (convention) {
            case PERIODIC -> BigDecimal.valueOf(-effectiveFreq);
            case ANNUAL -> BigDecimal.valueOf(-1);
            case CONTINUOUS -> null;
        };

        BigDecimal low = domainMin != null
                ? domainMin.multiply(new BigDecimal("0.9"), MC)
                : new BigDecimal("-0.5");
        BigDecimal high = BigDecimal.ONE;

        if (!isWithinExponentLimit(low, convention, effectiveFreq, maxTau)) {
            low = domainMin != null
                    ? domainMin.multiply(new BigDecimal("0.5"), MC)
                    : new BigDecimal("-0.1");
        }

        BigDecimal fLow = prepared.dirtyPrice(low, convention, effectiveFreq).subtract(targetDirty, MC);
        for (int step = 0; step < MAX_BRACKET_STEPS && fLow.signum() < 0; step++) {
            BigDecimal nextLow = domainMin != null
                    ? low.add(domainMin, MC).divide(TWO, MC)
                    : low.multiply(TWO, MC);
            if (domainMin != null && nextLow.subtract(domainMin, MC).abs().compareTo(ASYMPTOTE_GUARD) <= 0) {
                break;
            }
            if (!isWithinExponentLimit(nextLow, convention, effectiveFreq, maxTau)) {
                break;
            }
            low = nextLow;
            fLow = prepared.dirtyPrice(low, convention, effectiveFreq).subtract(targetDirty, MC);
        }

        BigDecimal fHigh = prepared.dirtyPrice(high, convention, effectiveFreq).subtract(targetDirty, MC);
        for (int step = 0; step < MAX_BRACKET_STEPS && fHigh.signum() > 0; step++) {
            BigDecimal nextHigh = high.multiply(TWO, MC);
            if (nextHigh.compareTo(MAX_UPPER_YIELD) > 0
                    || !isWithinExponentLimit(nextHigh, convention, effectiveFreq, maxTau)) {
                break;
            }
            high = nextHigh;
            fHigh = prepared.dirtyPrice(high, convention, effectiveFreq).subtract(targetDirty, MC);
        }

        if (fLow.signum() == 0) {
            return low;
        }
        if (fHigh.signum() == 0) {
            return high;
        }
        if (fLow.signum() == fHigh.signum()) {
            throw new BondValidationException(
                    "Unable to bracket YTM for targetDirtyPrice=" + targetDirty
                            + " within numerical domain [" + low + ", " + high + "]");
        }

        BigDecimal scale = bond.faceValue().divide(ONE_HUNDRED, MC).max(BigDecimal.ONE);
        BigDecimal priceTol = BASE_PRICE_TOL.multiply(scale, MC);
        BigDecimal strictPriceTol = STRICT_PRICE_TOL.multiply(scale, MC);

        BigDecimal y = bond.couponRate();
        if (y.compareTo(low) <= 0 || y.compareTo(high) >= 0) {
            y = low.add(high, MC).divide(TWO, MC);
        }

        int expectedSlopeSign = fHigh.subtract(fLow, MC).signum(); // -1 for decreasing P(y)

        for (int iter = 0; iter < MAX_ITERATIONS; iter++) {
            BondPricer.PriceAndWeightedSum eval = prepared.dirtyPriceAndWeightedSum(y, convention, effectiveFreq);
            BigDecimal f = eval.dirtyPrice().subtract(targetDirty, MC);

            if (f.abs().compareTo(strictPriceTol) <= 0) {
                return y;
            }

            if (f.signum() == fLow.signum()) {
                low = y;
                fLow = f;
            } else {
                high = y;
                fHigh = f;
            }

            BigDecimal deriv = analyticalDerivative(eval.weightedSum(), y, convention, effectiveFreq);
            BigDecimal nextY = low.add(high, MC).divide(TWO, MC);
            boolean derivValid = deriv.abs().compareTo(DERIVATIVE_FLOOR) > 0
                    && deriv.signum() == expectedSlopeSign;

            if (derivValid) {
                BigDecimal newton = y.subtract(f.divide(deriv, MC), MC);
                if (newton.compareTo(low) > 0 && newton.compareTo(high) < 0) {
                    nextY = newton;
                }
            }

            boolean priceConverged = f.abs().compareTo(priceTol) <= 0;
            boolean stepConverged = nextY.subtract(y, MC).abs().compareTo(YIELD_STEP_TOL) <= 0
                    || high.subtract(low, MC).abs().compareTo(BRACKET_TOL) <= 0;
            if (priceConverged && stepConverged) {
                return nextY;
            }

            y = nextY;
        }

        throw new BondValidationException(
                "YTM solver did not converge within " + MAX_ITERATIONS
                        + " iterations for targetDirtyPrice=" + targetDirty);
    }

    private static BigDecimal analyticalDerivative(
            BigDecimal weightedSum,
            BigDecimal marketYield,
            CompoundingConvention convention,
            Integer effectiveFreq
    ) {
        if (convention == CompoundingConvention.CONTINUOUS) {
            return weightedSum.negate(MC);
        }
        int freq = convention == CompoundingConvention.ANNUAL ? 1 : effectiveFreq;
        BigDecimal factor = BigDecimal.ONE.add(
                marketYield.divide(BigDecimal.valueOf(freq), MC), MC);
        return weightedSum.divide(factor, MC).negate(MC);
    }

    private static boolean isWithinExponentLimit(
            BigDecimal yield,
            CompoundingConvention convention,
            Integer effectiveFreq,
            BigDecimal maxTau
    ) {
        if (convention == CompoundingConvention.CONTINUOUS) {
            return yield.abs().multiply(maxTau, MC).compareTo(MAX_SAFE_LOG_EXPONENT) <= 0;
        }
        int freq = convention == CompoundingConvention.ANNUAL ? 1 : effectiveFreq;
        BigDecimal freqBd = BigDecimal.valueOf(freq);
        BigDecimal factor = BigDecimal.ONE.add(yield.divide(freqBd, MC), MC);
        if (factor.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        BigDecimal logExp = BigDecimalMath.ln(factor).abs()
                .multiply(freqBd, MC)
                .multiply(maxTau, MC);
        return logExp.compareTo(MAX_SAFE_LOG_EXPONENT) <= 0;
    }
}
