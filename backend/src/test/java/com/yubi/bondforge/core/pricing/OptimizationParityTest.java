package com.yubi.bondforge.core.pricing;

import com.yubi.bondforge.core.daycount.DayCountCalculator;
import com.yubi.bondforge.core.daycount.DayCountCalculators;
import com.yubi.bondforge.core.daycount.DayCountContext;
import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BondPricingResult;
import com.yubi.bondforge.core.domain.BondRiskMetrics;
import com.yubi.bondforge.core.domain.CashFlow;
import com.yubi.bondforge.core.domain.CashFlowPresentValue;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import com.yubi.bondforge.core.schedule.CashFlowScheduleGenerator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OptimizationParityTest {

    private static final MathContext MC = BigDecimalMath.MC;
    private static final BigDecimal PRICE_PARITY_TOL = new BigDecimal("1E-28");
    private static final BigDecimal RISK_PARITY_TOL = new BigDecimal("1E-24");
    private static final BigDecimal YIELD_PARITY_TOL = new BigDecimal("1E-12");

    @Test
    void regularSemiAnnualPeriodicAndContinuousMatchReference() {
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2030, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        LocalDate settle = LocalDate.of(2025, 4, 15);
        assertFullParity(bond, new MarketDataSnapshot(settle, new BigDecimal("0.05"), 2, CompoundingConvention.PERIODIC));
        assertFullParity(bond, new MarketDataSnapshot(settle, new BigDecimal("0.05"), null, CompoundingConvention.CONTINUOUS));
    }

    @Test
    void shortAndLongStubsMatchReference() {
        Bond shortFirst = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.045"))
                .issueDate(LocalDate.of(2025, 3, 1))
                .firstCouponDate(LocalDate.of(2025, 6, 15))
                .maturityDate(LocalDate.of(2028, 6, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();
        assertFullParity(shortFirst, new MarketDataSnapshot(
                LocalDate.of(2025, 4, 10), new BigDecimal("0.051"), 2, CompoundingConvention.PERIODIC));

        Bond longStubs = Bond.builder()
                .isin("GB0002634946")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2024, 11, 1))
                .firstCouponDate(LocalDate.of(2025, 6, 15))
                .penultimateCouponDate(LocalDate.of(2025, 12, 15))
                .maturityDate(LocalDate.of(2026, 9, 1))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();
        assertFullParity(longStubs, new MarketDataSnapshot(
                LocalDate.of(2025, 2, 1), new BigDecimal("0.055"), 2, CompoundingConvention.PERIODIC));
    }

    @Test
    void zeroCouponBondMatchesReference() {
        Bond zeroCoupon = Bond.builder()
                .isin("US0378331005")
                .faceValue(new BigDecimal("1000"))
                .couponRate(BigDecimal.ZERO)
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2030, 1, 15))
                .couponFrequency(CouponFrequency.ZERO_COUPON)
                .dayCountConvention(DayCountConvention.ACT_365_FIXED)
                .build();

        LocalDate settle = LocalDate.of(2025, 7, 1);
        assertFullParity(zeroCoupon, new MarketDataSnapshot(settle, new BigDecimal("0.048"), 2, CompoundingConvention.PERIODIC));
        assertFullParity(zeroCoupon, new MarketDataSnapshot(settle, new BigDecimal("0.048"), null, CompoundingConvention.CONTINUOUS));
    }

    @Test
    void negativeYieldsIncludingNearLowerBoundaryMatchReference() {
        Bond bond = Bond.builder()
                .isin("DE0001102309")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2030, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        LocalDate settle = LocalDate.of(2025, 4, 15);
        assertFullParity(bond, new MarketDataSnapshot(settle, new BigDecimal("-0.02"), 2, CompoundingConvention.PERIODIC));
        assertFullParity(bond, new MarketDataSnapshot(settle, new BigDecimal("-1.85"), 2, CompoundingConvention.PERIODIC));
    }

    @Test
    void thirtyYearMonthlyBondMatchesReference() {
        Bond bond30Y = Bond.builder()
                .isin("US0378331005")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.055"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2055, 1, 15))
                .couponFrequency(CouponFrequency.MONTHLY)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        assertFullParity(bond30Y, new MarketDataSnapshot(
                LocalDate.of(2025, 4, 20), new BigDecimal("0.052"), 12, CompoundingConvention.PERIODIC));
    }

    @Test
    void irregularDayCountPeriodsMatchReference() {
        Bond isdaBond = Bond.builder()
                .isin("GB0002634946")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.042"))
                .issueDate(LocalDate.of(2023, 12, 15))
                .maturityDate(LocalDate.of(2029, 12, 15))
                .couponFrequency(CouponFrequency.QUARTERLY)
                .dayCountConvention(DayCountConvention.ACT_ACT_ISDA)
                .build();
        assertFullParity(isdaBond, new MarketDataSnapshot(
                LocalDate.of(2024, 2, 20), new BigDecimal("0.047"), 4, CompoundingConvention.PERIODIC));

        Bond act365Monthly = Bond.builder()
                .isin("DE0001102309")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.072"))
                .issueDate(LocalDate.of(2024, 1, 31))
                .maturityDate(LocalDate.of(2027, 1, 31))
                .couponFrequency(CouponFrequency.MONTHLY)
                .dayCountConvention(DayCountConvention.ACT_365_FIXED)
                .build();
        assertFullParity(act365Monthly, new MarketDataSnapshot(
                LocalDate.of(2024, 3, 15), new BigDecimal("0.068"), 12, CompoundingConvention.PERIODIC));
    }

    private static void assertFullParity(Bond bond, MarketDataSnapshot marketData) {
        BondPricingResult actual = BondPricer.price(bond, marketData);
        ReferencePricing ref = referencePrice(bond, marketData);

        assertEquals(0, ref.accrued.compareTo(actual.accruedInterest()), "accruedInterest exact parity");
        assertClose("dirtyPrice", ref.dirty, actual.dirtyPrice(), PRICE_PARITY_TOL);
        assertClose("cleanPrice", ref.clean, actual.cleanPrice(), PRICE_PARITY_TOL);
        assertEquals(ref.dfs.length, actual.cashFlowPresentValues().size());
        for (int i = 0; i < ref.dfs.length; i++) {
            CashFlowPresentValue cfPv = actual.cashFlowPresentValues().get(i);
            assertClose("df[" + i + "]", ref.dfs[i], cfPv.discountFactor(), PRICE_PARITY_TOL);
            assertClose("pv[" + i + "]", ref.pvs[i], cfPv.presentValue(), PRICE_PARITY_TOL);
        }

        BigDecimal ytmFromClean = YieldCalculator.yieldFromCleanPrice(
                bond,
                marketData.settlementDate(),
                actual.cleanPrice(),
                marketData.compoundingFrequency(),
                marketData.compoundingConvention());
        assertClose("ytmFromClean", marketData.marketYield(), ytmFromClean, YIELD_PARITY_TOL);

        BigDecimal ytmFromDirty = YieldCalculator.yieldFromDirtyPrice(
                bond,
                marketData.settlementDate(),
                actual.dirtyPrice(),
                marketData.compoundingFrequency(),
                marketData.compoundingConvention());
        assertClose("ytmFromDirty", marketData.marketYield(), ytmFromDirty, YIELD_PARITY_TOL);

        BondRiskMetrics risk = RiskAnalyticsCalculator.calculate(bond, marketData);
        BigDecimal oneBps = new BigDecimal("0.0001");
        BigDecimal yUp = marketData.marketYield().add(oneBps, MC);
        BigDecimal yDown = marketData.marketYield().subtract(oneBps, MC);
        BigDecimal refPUp = referencePrice(bond, new MarketDataSnapshot(
                marketData.settlementDate(), yUp, marketData.compoundingFrequency(), marketData.compoundingConvention())).dirty;
        BigDecimal refPDown = referencePrice(bond, new MarketDataSnapshot(
                marketData.settlementDate(), yDown, marketData.compoundingFrequency(), marketData.compoundingConvention())).dirty;
        BigDecimal refDv01 = refPDown.subtract(refPUp, MC).divide(BigDecimal.valueOf(2), MC);
        assertClose("dv01", refDv01, risk.dv01(), RISK_PARITY_TOL);
        assertTrue(risk.macaulayDuration().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(risk.modifiedDuration().compareTo(BigDecimal.ZERO) > 0);
        assertTrue(risk.convexity().compareTo(BigDecimal.ZERO) > 0);
    }

    private static ReferencePricing referencePrice(Bond bond, MarketDataSnapshot marketData) {
        List<CashFlow> fullSchedule = CashFlowScheduleGenerator.generate(bond);
        LocalDate settle = marketData.settlementDate();
        List<CashFlow> future = fullSchedule.stream()
                .filter(cf -> cf.accrualEndDate().isAfter(settle))
                .toList();
        DayCountCalculator dc = DayCountCalculators.forConvention(bond.dayCountConvention());

        BigDecimal accrued = BigDecimal.ZERO;
        if (bond.couponFrequency() != CouponFrequency.ZERO_COUPON) {
            for (CashFlow cf : fullSchedule) {
                if (!settle.isBefore(cf.accrualStartDate()) && settle.isBefore(cf.accrualEndDate())) {
                    if (!settle.equals(cf.accrualStartDate())) {
                        DayCountContext ctx = DayCountContext.of(bond.couponFrequency(), cf.referencePeriods());
                        BigDecimal yf = dc.yearFraction(cf.accrualStartDate(), settle, ctx);
                        accrued = bond.faceValue().multiply(bond.couponRate(), MC).multiply(yf, MC);
                    }
                    break;
                }
            }
        }

        int n = future.size();
        BigDecimal[] dfs = new BigDecimal[n];
        BigDecimal[] pvs = new BigDecimal[n];
        BigDecimal dirty = BigDecimal.ZERO;
        if (n > 0) {
            CashFlow first = future.get(0);
            DayCountContext firstCtx = bond.couponFrequency().isZeroCoupon()
                    ? DayCountContext.empty()
                    : DayCountContext.of(bond.couponFrequency(), first.referencePeriods());
            BigDecimal tau = dc.yearFraction(settle, first.accrualEndDate(), firstCtx);
            CompoundingConvention conv = marketData.compoundingConvention();
            int freq = switch (conv) {
                case CONTINUOUS -> 0;
                case ANNUAL -> 1;
                case PERIODIC -> marketData.compoundingFrequency() != null
                        ? marketData.compoundingFrequency()
                        : bond.couponFrequency().getPeriodsPerYear();
            };
            for (int i = 0; i < n; i++) {
                CashFlow cf = future.get(i);
                if (i > 0) {
                    tau = tau.add(cf.yearFraction(), MC);
                }
                BigDecimal df = switch (conv) {
                    case PERIODIC -> {
                        BigDecimal fBd = BigDecimal.valueOf(freq);
                        BigDecimal base = BigDecimal.ONE.add(marketData.marketYield().divide(fBd, MC), MC);
                        yield BigDecimalMath.pow(base, fBd.multiply(tau, MC).negate(MC));
                    }
                    case ANNUAL -> BigDecimalMath.pow(BigDecimal.ONE.add(marketData.marketYield(), MC), tau.negate(MC));
                    case CONTINUOUS -> BigDecimalMath.exp(marketData.marketYield().multiply(tau, MC).negate(MC));
                };
                BigDecimal pv = cf.totalAmount().multiply(df, MC);
                dfs[i] = df;
                pvs[i] = pv;
                dirty = dirty.add(pv, MC);
            }
        }
        return new ReferencePricing(accrued, dirty, dirty.subtract(accrued, MC), dfs, pvs);
    }

    private static void assertClose(String label, BigDecimal expected, BigDecimal actual, BigDecimal tol) {
        BigDecimal scale = expected.abs().max(BigDecimal.ONE);
        BigDecimal relDiff = expected.subtract(actual, MC).abs().divide(scale, MC);
        assertTrue(relDiff.compareTo(tol) <= 0,
                label + " parity mismatch: expected=" + expected + ", actual=" + actual + ", relDiff=" + relDiff);
    }

    private record ReferencePricing(
            BigDecimal accrued,
            BigDecimal dirty,
            BigDecimal clean,
            BigDecimal[] dfs,
            BigDecimal[] pvs
    ) {
    }
}
