package com.yubi.bondforge.core.pricing;

import com.yubi.bondforge.core.validation.BondValidationException;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/**
 * Deterministic {@link BigDecimal} transcendental math using internal 55-digit guard precision
 * ({@link #GUARD_MC}) and rounding final outputs to {@link MathContext#DECIMAL128} (34 digits).
 * Zero {@code double} or {@code float} conversions are used.
 */
public final class BigDecimalMath {

    public static final MathContext MC = MathContext.DECIMAL128;
    static final MathContext GUARD_MC = new MathContext(55, RoundingMode.HALF_EVEN);
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final BigDecimal HALF = new BigDecimal("0.5");
    private static final BigDecimal LOWER_LN_BOUND = new BigDecimal("0.66");
    private static final BigDecimal UPPER_LN_BOUND = new BigDecimal("1.5");
    private static final BigDecimal CONVERGENCE_EPSILON = new BigDecimal("1E-52");
    private static final BigDecimal MAX_EXP_ABS = new BigDecimal("10000");
    private static final int MAX_SERIES_ITERATIONS = 250;
    private static final int MAX_REDUCTION_STEPS = 128;

    private BigDecimalMath() {
    }

    /**
     * Computes {@code base^exponent} for {@code base > 0}, rounded to {@link MathContext#DECIMAL128}.
     */
    public static BigDecimal pow(BigDecimal base, BigDecimal exponent) {
        if (base == null || exponent == null) {
            throw new BondValidationException("base and exponent must not be null");
        }
        if (base.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BondValidationException("pow base must be strictly positive, got: " + base);
        }
        if (exponent.compareTo(BigDecimal.ZERO) == 0 || base.compareTo(BigDecimal.ONE) == 0) {
            return BigDecimal.ONE;
        }

        // Exact integer exponent fast path using guard precision before final DECIMAL128 rounding
        BigDecimal strippedExp = exponent.stripTrailingZeros();
        if (strippedExp.scale() <= 0) {
            try {
                int intExp = strippedExp.intValueExact();
                BigDecimal raw = intExp >= 0
                        ? base.pow(intExp, GUARD_MC)
                        : BigDecimal.ONE.divide(base.pow(-intExp, GUARD_MC), GUARD_MC);
                return raw.round(MC);
            } catch (ArithmeticException ignored) {
                // Overflowed int range; fall through to exp(exponent * ln(base))
            }
        }

        BigDecimal lnBase = lnInternal(base);
        BigDecimal product = exponent.multiply(lnBase, GUARD_MC);
        return expInternal(product).round(MC);
    }

    /**
     * Computes natural logarithm {@code ln(x)} for {@code x > 0}, rounded to {@link MathContext#DECIMAL128}.
     */
    public static BigDecimal ln(BigDecimal x) {
        if (x == null || x.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BondValidationException("ln argument must be strictly positive, got: " + x);
        }
        return lnInternal(x).round(MC);
    }

    /**
     * Computes {@code exp(x)}, rounded to {@link MathContext#DECIMAL128}.
     */
    public static BigDecimal exp(BigDecimal x) {
        if (x == null) {
            throw new BondValidationException("exp argument must not be null");
        }
        return expInternal(x).round(MC);
    }

    /**
     * Computes {@code ln(x)} at internal 55-digit guard precision without final rounding.
     */
    static BigDecimal lnGuard(BigDecimal x) {
        if (x == null || x.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BondValidationException("ln argument must be strictly positive, got: " + x);
        }
        return lnInternal(x);
    }

    /**
     * Computes {@code exp(x)} at internal 55-digit guard precision without final rounding.
     */
    static BigDecimal expGuard(BigDecimal x) {
        if (x == null) {
            throw new BondValidationException("exp argument must not be null");
        }
        return expInternal(x);
    }

    private static BigDecimal lnInternal(BigDecimal x) {
        if (x.compareTo(BigDecimal.ONE) == 0) {
            return BigDecimal.ZERO;
        }

        int reductions = 0;
        BigDecimal reduced = x;
        while (reduced.compareTo(UPPER_LN_BOUND) > 0 || reduced.compareTo(LOWER_LN_BOUND) < 0) {
            if (reductions >= MAX_REDUCTION_STEPS) {
                throw new BondValidationException("ln argument range reduction exceeded limit: " + x);
            }
            reduced = reduced.sqrt(GUARD_MC);
            reductions++;
        }

        BigDecimal u = reduced.subtract(BigDecimal.ONE, GUARD_MC)
                .divide(reduced.add(BigDecimal.ONE, GUARD_MC), GUARD_MC);
        BigDecimal u2 = u.multiply(u, GUARD_MC);
        BigDecimal term = u;
        BigDecimal sum = u;

        for (int k = 1; k <= MAX_SERIES_ITERATIONS; k++) {
            term = term.multiply(u2, GUARD_MC);
            BigDecimal addend = term.divide(BigDecimal.valueOf(2L * k + 1L), GUARD_MC);
            sum = sum.add(addend, GUARD_MC);
            if (addend.abs().compareTo(CONVERGENCE_EPSILON) <= 0) {
                break;
            }
        }

        BigDecimal result = sum.multiply(TWO, GUARD_MC);
        if (reductions > 0) {
            result = result.multiply(TWO.pow(reductions, GUARD_MC), GUARD_MC);
        }
        return result;
    }

    private static BigDecimal expInternal(BigDecimal x) {
        if (x.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ONE;
        }
        BigDecimal absX = x.abs();
        if (absX.compareTo(MAX_EXP_ABS) > 0) {
            throw new BondValidationException("exp exponent magnitude exceeds safe bound: " + x);
        }

        boolean negative = x.signum() < 0;
        int halvings = 0;
        while (absX.compareTo(HALF) > 0) {
            absX = absX.multiply(HALF, GUARD_MC);
            halvings++;
        }

        BigDecimal sum = BigDecimal.ONE;
        BigDecimal term = BigDecimal.ONE;
        for (int k = 1; k <= MAX_SERIES_ITERATIONS; k++) {
            term = term.multiply(absX, GUARD_MC).divide(BigDecimal.valueOf(k), GUARD_MC);
            sum = sum.add(term, GUARD_MC);
            if (term.abs().compareTo(CONVERGENCE_EPSILON) <= 0) {
                break;
            }
        }

        for (int i = 0; i < halvings; i++) {
            sum = sum.multiply(sum, GUARD_MC);
        }

        return negative ? BigDecimal.ONE.divide(sum, GUARD_MC) : sum;
    }
}
