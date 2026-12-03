package com.yubi.bondforge.core.pricing;

import com.yubi.bondforge.core.daycount.DayCountCalculator;
import com.yubi.bondforge.core.daycount.DayCountCalculators;
import com.yubi.bondforge.core.daycount.DayCountContext;
import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BondPricingResult;
import com.yubi.bondforge.core.domain.CashFlow;
import com.yubi.bondforge.core.domain.CashFlowPresentValue;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import com.yubi.bondforge.core.schedule.CashFlowScheduleGenerator;
import com.yubi.bondforge.core.schedule.HolidayCalendar;
import com.yubi.bondforge.core.schedule.ScheduleDirection;
import com.yubi.bondforge.core.validation.BondValidationException;
import com.yubi.bondforge.core.validation.TermSheetValidator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic high-precision bond pricing engine computing accrued interest, dirty price,
 * clean price, per-100 normalized quotes, and individual cash-flow present values.
 *
 * <h3>Documented Pricing Assumptions</h3>
 * <ul>
 *   <li><b>Discounting Date:</b> Cash flows are discounted to their unadjusted {@code accrualEndDate},
 *       matching {@link CashFlow#yearFraction()} and {@link CashFlow#referencePeriods()}.</li>
 *   <li><b>Cash-Flow Entitlement:</b> A cash flow is included iff {@code cf.accrualEndDate().isAfter(settlementDate)}.
 *       Settlement on a coupon date excludes that coupon and resets accrued interest to {@code 0}.</li>
 *   <li><b>Zero-Coupon Bonds:</b> {@code PERIODIC} compounding requires an explicit positive
 *       {@link MarketDataSnapshot#compoundingFrequency()}; {@code ACT_ACT_ICMA} is rejected rather
 *       than silently substituted.</li>
 * </ul>
 */
public final class BondPricer {

    private static final MathContext MC = BigDecimalMath.MC;
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    private BondPricer() {
    }

    public static BondPricingResult price(Bond bond, MarketDataSnapshot marketData) {
        return price(bond, marketData, ScheduleDirection.BACKWARD, HolidayCalendar.weekendOnly());
    }

    public static BondPricingResult price(
            Bond bond,
            MarketDataSnapshot marketData,
            ScheduleDirection direction,
            HolidayCalendar calendar
    ) {
        TermSheetValidator.validateForPricing(bond, marketData);

        List<CashFlow> fullSchedule = CashFlowScheduleGenerator.generate(bond, direction, calendar);
        LocalDate settlement = marketData.settlementDate();

        List<CashFlow> futureFlows = fullSchedule.stream()
                .filter(cf -> cf.accrualEndDate().isAfter(settlement))
                .toList();

        DayCountCalculator dayCount = DayCountCalculators.forConvention(bond.dayCountConvention());
        BigDecimal accruedInterest = computeAccruedInterest(bond, fullSchedule, settlement, dayCount);

        CompoundingConvention convention = marketData.compoundingConvention();
        Integer effectiveFreq = resolveEffectiveFrequency(bond, marketData, convention);
        validateYieldFactor(marketData.marketYield(), convention, effectiveFreq);

        List<CashFlowPresentValue> pvList = discountFutureFlows(
                bond, futureFlows, settlement, marketData.marketYield(), convention, effectiveFreq, dayCount);

        BigDecimal dirtyPrice = BigDecimal.ZERO;
        for (CashFlowPresentValue pv : pvList) {
            dirtyPrice = dirtyPrice.add(pv.presentValue(), MC);
        }
        BigDecimal cleanPrice = dirtyPrice.subtract(accruedInterest, MC);

        return new BondPricingResult(
                bond.isin(),
                bond.currency(),
                settlement,
                marketData.marketYield(),
                convention,
                effectiveFreq,
                dirtyPrice,
                accruedInterest,
                cleanPrice,
                normalizePer100(dirtyPrice, bond.faceValue()),
                normalizePer100(accruedInterest, bond.faceValue()),
                normalizePer100(cleanPrice, bond.faceValue()),
                pvList
        );
    }

    private static BigDecimal computeAccruedInterest(
            Bond bond,
            List<CashFlow> fullSchedule,
            LocalDate settlement,
            DayCountCalculator dayCount
    ) {
        if (bond.couponFrequency() == CouponFrequency.ZERO_COUPON) {
            return BigDecimal.ZERO;
        }
        CashFlow currentPeriod = findCurrentPeriod(fullSchedule, settlement);
        if (currentPeriod == null || settlement.equals(currentPeriod.accrualStartDate())) {
            return BigDecimal.ZERO;
        }

        DayCountContext context = DayCountContext.of(
                bond.couponFrequency(), currentPeriod.referencePeriods());
        BigDecimal accruedYf = dayCount.yearFraction(
                currentPeriod.accrualStartDate(), settlement, context);

        return bond.faceValue()
                .multiply(bond.couponRate(), MC)
                .multiply(accruedYf, MC);
    }

    private static List<CashFlowPresentValue> discountFutureFlows(
            Bond bond,
            List<CashFlow> futureFlows,
            LocalDate settlement,
            BigDecimal marketYield,
            CompoundingConvention convention,
            Integer effectiveFreq,
            DayCountCalculator dayCount
    ) {
        if (futureFlows.isEmpty()) {
            return List.of();
        }

        List<CashFlowPresentValue> result = new ArrayList<>(futureFlows.size());
        CashFlow first = futureFlows.get(0);

        if (bond.couponFrequency() == CouponFrequency.ZERO_COUPON
                && bond.dayCountConvention() == DayCountConvention.ACT_ACT_ICMA) {
            throw new BondValidationException(
                    "ACT_ACT_ICMA cannot be used to discount a ZERO_COUPON bond without a coupon period");
        }

        DayCountContext firstCtx = bond.couponFrequency().isZeroCoupon()
                ? DayCountContext.empty()
                : DayCountContext.of(bond.couponFrequency(), first.referencePeriods());

        BigDecimal cumulativeTau = dayCount.yearFraction(settlement, first.accrualEndDate(), firstCtx);

        for (int i = 0; i < futureFlows.size(); i++) {
            CashFlow cf = futureFlows.get(i);
            if (i > 0) {
                cumulativeTau = cumulativeTau.add(cf.yearFraction(), MC);
            }

            BigDecimal df = computeDiscountFactor(marketYield, cumulativeTau, convention, effectiveFreq);
            BigDecimal pv = cf.totalAmount().multiply(df, MC);
            result.add(new CashFlowPresentValue(cf, cumulativeTau, df, pv));
        }

        return List.copyOf(result);
    }

    private static BigDecimal computeDiscountFactor(
            BigDecimal yield,
            BigDecimal tau,
            CompoundingConvention convention,
            Integer freq
    ) {
        return switch (convention) {
            case PERIODIC -> {
                BigDecimal freqBd = BigDecimal.valueOf(freq);
                BigDecimal base = BigDecimal.ONE.add(yield.divide(freqBd, MC), MC);
                BigDecimal exponent = freqBd.multiply(tau, MC).negate(MC);
                yield BigDecimalMath.pow(base, exponent);
            }
            case ANNUAL -> {
                BigDecimal base = BigDecimal.ONE.add(yield, MC);
                yield BigDecimalMath.pow(base, tau.negate(MC));
            }
            case CONTINUOUS -> BigDecimalMath.exp(yield.multiply(tau, MC).negate(MC));
        };
    }

    private static Integer resolveEffectiveFrequency(
            Bond bond,
            MarketDataSnapshot marketData,
            CompoundingConvention convention
    ) {
        return switch (convention) {
            case CONTINUOUS -> null;
            case ANNUAL -> 1;
            case PERIODIC -> {
                if (marketData.compoundingFrequency() != null) {
                    yield marketData.compoundingFrequency();
                }
                if (bond.couponFrequency().isZeroCoupon()) {
                    throw new BondValidationException(
                            "PERIODIC compounding requires an explicit compoundingFrequency for ZERO_COUPON bonds");
                }
                yield bond.couponFrequency().getPeriodsPerYear();
            }
        };
    }

    private static void validateYieldFactor(
            BigDecimal marketYield,
            CompoundingConvention convention,
            Integer freq
    ) {
        if (convention == CompoundingConvention.CONTINUOUS) {
            return;
        }
        if (freq == null || freq <= 0) {
            throw new BondValidationException("Compounding frequency must be positive, got: " + freq);
        }
        BigDecimal factor = BigDecimal.ONE.add(
                marketYield.divide(BigDecimal.valueOf(freq), MC), MC);
        if (factor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BondValidationException(
                    "marketYield (" + marketYield + ") with compoundingFrequency ("
                            + freq + ") yields non-positive discount factor: " + factor);
        }
    }

    private static BigDecimal normalizePer100(BigDecimal monetaryAmount, BigDecimal faceValue) {
        return monetaryAmount.multiply(ONE_HUNDRED, MC).divide(faceValue, MC);
    }

    private static CashFlow findCurrentPeriod(List<CashFlow> schedule, LocalDate settlement) {
        for (CashFlow cf : schedule) {
            if (!settlement.isBefore(cf.accrualStartDate())
                    && settlement.isBefore(cf.accrualEndDate())) {
                return cf;
            }
        }
        return null;
    }
}
