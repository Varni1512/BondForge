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

        CompoundingConvention convention = marketData.compoundingConvention();
        Integer effectiveFreq = resolveEffectiveFrequency(bond, marketData, convention);
        PreparedPricing prepared = prepare(bond, marketData.settlementDate(), direction, calendar);
        return prepared.price(marketData.marketYield(), convention, effectiveFreq);
    }

    static PreparedPricing prepare(
            Bond bond,
            LocalDate settlement,
            ScheduleDirection direction,
            HolidayCalendar calendar
    ) {
        List<CashFlow> fullSchedule = CashFlowScheduleGenerator.generate(bond, direction, calendar);
        List<CashFlow> futureFlows = new ArrayList<>(fullSchedule.size());
        for (CashFlow cf : fullSchedule) {
            if (cf.accrualEndDate().isAfter(settlement)) {
                futureFlows.add(cf);
            }
        }

        DayCountCalculator dayCount = DayCountCalculators.forConvention(bond.dayCountConvention());
        BigDecimal accruedInterest = computeAccruedInterest(bond, fullSchedule, settlement, dayCount);

        int n = futureFlows.size();
        BigDecimal[] cumulativeTaus = new BigDecimal[n];
        BigDecimal[] stepTaus = new BigDecimal[n];
        BigDecimal[] totalAmounts = new BigDecimal[n];

        if (n > 0) {
            if (bond.couponFrequency() == CouponFrequency.ZERO_COUPON
                    && bond.dayCountConvention() == DayCountConvention.ACT_ACT_ICMA) {
                throw new BondValidationException(
                        "ACT_ACT_ICMA cannot be used to discount a ZERO_COUPON bond without a coupon period");
            }

            CashFlow first = futureFlows.get(0);
            DayCountContext firstCtx = bond.couponFrequency().isZeroCoupon()
                    ? DayCountContext.empty()
                    : DayCountContext.of(bond.couponFrequency(), first.referencePeriods());

            BigDecimal cumulativeTau = dayCount.yearFraction(settlement, first.accrualEndDate(), firstCtx);
            cumulativeTaus[0] = cumulativeTau;
            totalAmounts[0] = first.totalAmount();

            for (int i = 1; i < n; i++) {
                CashFlow cf = futureFlows.get(i);
                BigDecimal stepTau = cf.yearFraction();
                cumulativeTau = cumulativeTau.add(stepTau, MC);
                cumulativeTaus[i] = cumulativeTau;
                stepTaus[i] = stepTau;
                totalAmounts[i] = cf.totalAmount();
            }
        }

        return new PreparedPricing(
                bond,
                settlement,
                accruedInterest,
                List.copyOf(futureFlows),
                cumulativeTaus,
                stepTaus,
                totalAmounts
        );
    }

    static final class PreparedPricing {
        private final Bond bond;
        private final LocalDate settlement;
        private final BigDecimal accruedInterest;
        private final List<CashFlow> futureFlows;
        private final BigDecimal[] cumulativeTaus;
        private final BigDecimal[] stepTaus;
        private final BigDecimal[] totalAmounts;

        private PreparedPricing(
                Bond bond,
                LocalDate settlement,
                BigDecimal accruedInterest,
                List<CashFlow> futureFlows,
                BigDecimal[] cumulativeTaus,
                BigDecimal[] stepTaus,
                BigDecimal[] totalAmounts
        ) {
            this.bond = bond;
            this.settlement = settlement;
            this.accruedInterest = accruedInterest;
            this.futureFlows = futureFlows;
            this.cumulativeTaus = cumulativeTaus;
            this.stepTaus = stepTaus;
            this.totalAmounts = totalAmounts;
        }

        BigDecimal accruedInterest() {
            return accruedInterest;
        }

        BigDecimal maxTau() {
            return cumulativeTaus.length == 0 ? BigDecimal.ONE : cumulativeTaus[cumulativeTaus.length - 1];
        }

        BondPricingResult price(BigDecimal marketYield, CompoundingConvention convention, Integer effectiveFreq) {
            Evaluation eval = evaluate(marketYield, convention, effectiveFreq, true, false);
            BigDecimal cleanPrice = eval.dirtyPrice().subtract(accruedInterest, MC);
            return new BondPricingResult(
                    bond.isin(),
                    bond.currency(),
                    settlement,
                    marketYield,
                    convention,
                    effectiveFreq,
                    eval.dirtyPrice(),
                    accruedInterest,
                    cleanPrice,
                    normalizePer100(eval.dirtyPrice(), bond.faceValue()),
                    normalizePer100(accruedInterest, bond.faceValue()),
                    normalizePer100(cleanPrice, bond.faceValue()),
                    eval.pvList()
            );
        }

        BigDecimal dirtyPrice(BigDecimal marketYield, CompoundingConvention convention, Integer effectiveFreq) {
            return evaluate(marketYield, convention, effectiveFreq, false, false).dirtyPrice();
        }

        PriceAndWeightedSum dirtyPriceAndWeightedSum(
                BigDecimal marketYield,
                CompoundingConvention convention,
                Integer effectiveFreq
        ) {
            Evaluation eval = evaluate(marketYield, convention, effectiveFreq, false, true);
            return new PriceAndWeightedSum(eval.dirtyPrice(), eval.weightedSum());
        }

        private Evaluation evaluate(
                BigDecimal marketYield,
                CompoundingConvention convention,
                Integer effectiveFreq,
                boolean buildPvList,
                boolean computeWeightedSum
        ) {
            validateYieldFactor(marketYield, convention, effectiveFreq);

            int n = totalAmounts.length;
            if (n == 0) {
                return new Evaluation(BigDecimal.ZERO, BigDecimal.ZERO, List.of());
            }

            List<CashFlowPresentValue> pvList = buildPvList ? new ArrayList<>(n) : null;
            BigDecimal exponentFactor = computeExponentFactor(marketYield, convention, effectiveFreq);
            boolean isZeroRate = exponentFactor == null;
            BigDecimal dfGuard = BigDecimal.ONE;
            BigDecimal prevStepTau = null;
            BigDecimal stepFactorGuard = null;

            BigDecimal dirtyPrice = BigDecimal.ZERO;
            BigDecimal weightedSum = BigDecimal.ZERO;

            for (int i = 0; i < n; i++) {
                BigDecimal df;
                if (isZeroRate) {
                    df = BigDecimal.ONE;
                } else {
                    if (i == 0) {
                        dfGuard = BigDecimalMath.expGuard(
                                exponentFactor.multiply(cumulativeTaus[0], BigDecimalMath.GUARD_MC));
                    } else if (i == 1) {
                        prevStepTau = stepTaus[1];
                        dfGuard = BigDecimalMath.expGuard(
                                exponentFactor.multiply(cumulativeTaus[1], BigDecimalMath.GUARD_MC));
                    } else {
                        BigDecimal stepTau = stepTaus[i];
                        if (prevStepTau != null && stepTau.compareTo(prevStepTau) == 0) {
                            if (stepFactorGuard == null) {
                                stepFactorGuard = BigDecimalMath.expGuard(
                                        exponentFactor.multiply(stepTau, BigDecimalMath.GUARD_MC));
                            }
                            dfGuard = dfGuard.multiply(stepFactorGuard, BigDecimalMath.GUARD_MC);
                        } else {
                            prevStepTau = stepTau;
                            stepFactorGuard = null;
                            dfGuard = BigDecimalMath.expGuard(
                                    exponentFactor.multiply(cumulativeTaus[i], BigDecimalMath.GUARD_MC));
                        }
                    }
                    df = dfGuard.round(MC);
                }
                BigDecimal pv = totalAmounts[i].multiply(df, MC);
                dirtyPrice = dirtyPrice.add(pv, MC);
                if (computeWeightedSum) {
                    weightedSum = weightedSum.add(cumulativeTaus[i].multiply(pv, MC), MC);
                }
                if (buildPvList) {
                    pvList.add(new CashFlowPresentValue(futureFlows.get(i), cumulativeTaus[i], df, pv));
                }
            }

            return new Evaluation(dirtyPrice, weightedSum, buildPvList ? List.copyOf(pvList) : List.of());
        }

        private record Evaluation(
                BigDecimal dirtyPrice,
                BigDecimal weightedSum,
                List<CashFlowPresentValue> pvList
        ) {
        }

        private static BigDecimal computeExponentFactor(
                BigDecimal marketYield,
                CompoundingConvention convention,
                Integer effectiveFreq
        ) {
            return switch (convention) {
                case PERIODIC -> {
                    BigDecimal freqBd = BigDecimal.valueOf(effectiveFreq);
                    BigDecimal base = BigDecimal.ONE.add(marketYield.divide(freqBd, MC), MC);
                    if (base.compareTo(BigDecimal.ONE) == 0) {
                        yield null;
                    }
                    yield freqBd.multiply(BigDecimalMath.lnGuard(base), BigDecimalMath.GUARD_MC).negate();
                }
                case ANNUAL -> {
                    BigDecimal base = BigDecimal.ONE.add(marketYield, MC);
                    if (base.compareTo(BigDecimal.ONE) == 0) {
                        yield null;
                    }
                    yield BigDecimalMath.lnGuard(base).negate();
                }
                case CONTINUOUS -> {
                    if (marketYield.compareTo(BigDecimal.ZERO) == 0) {
                        yield null;
                    }
                    yield marketYield.negate();
                }
            };
        }
    }

    record PriceAndWeightedSum(BigDecimal dirtyPrice, BigDecimal weightedSum) {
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

    static Integer resolveEffectiveFrequency(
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
