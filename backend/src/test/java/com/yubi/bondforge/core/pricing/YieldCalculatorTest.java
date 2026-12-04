package com.yubi.bondforge.core.pricing;

import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BondPricingResult;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import com.yubi.bondforge.core.validation.BondValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;

class YieldCalculatorTest {

    private static final BigDecimal YIELD_TOLERANCE = new BigDecimal("1E-12");
    private static final BigDecimal PRICE_TOLERANCE = new BigDecimal("1E-10");

    @Test
    void solvesIndependentReferenceCleanAndDirtyPricesAcrossCompoundingModes() {
        // 5Y 6% semi-annual, Face=1000, 30/360 US -> 1043.760319654854674511162907013381 at y=0.05
        Bond fiveYear = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2030, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        BigDecimal ytmPeriodic = YieldCalculator.yieldFromCleanPrice(
                fiveYear, LocalDate.of(2025, 1, 15),
                new BigDecimal("1043.760319654854674511162907013381"),
                2, CompoundingConvention.PERIODIC);
        assertClose(new BigDecimal("0.05"), ytmPeriodic, YIELD_TOLERANCE);

        // 2Y Zero-coupon CONTINUOUS at y=0.06 -> 886.9204367171575155275652287698374
        Bond zero = Bond.builder()
                .isin("US0378331005")
                .faceValue(new BigDecimal("1000"))
                .couponRate(BigDecimal.ZERO)
                .issueDate(LocalDate.of(2025, 1, 1))
                .maturityDate(LocalDate.of(2027, 1, 1))
                .couponFrequency(CouponFrequency.ZERO_COUPON)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        BigDecimal ytmCont = YieldCalculator.yieldFromDirtyPrice(
                zero, LocalDate.of(2025, 1, 1),
                new BigDecimal("886.9204367171575155275652287698374"),
                null, CompoundingConvention.CONTINUOUS);
        assertClose(new BigDecimal("0.06"), ytmCont, YIELD_TOLERANCE);

        // Par bond on coupon date: YTM == couponRate
        BigDecimal ytmPar = YieldCalculator.yieldFromCleanPrice(
                fiveYear, LocalDate.of(2026, 1, 15),
                new BigDecimal("1000"), null, CompoundingConvention.PERIODIC);
        assertClose(new BigDecimal("0.06"), ytmPar, YIELD_TOLERANCE);
    }

    @Test
    void roundTripsMidPeriodActActIcmaAndIrregularStubsIncludingNegativeYield() {
        Bond icmaBond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2027, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        LocalDate settle = LocalDate.of(2025, 4, 15);
        BigDecimal[] testYields = {
                new BigDecimal("-0.005"),
                BigDecimal.ZERO,
                new BigDecimal("0.05"),
                new BigDecimal("0.12"),
                new BigDecimal("0.40")
        };

        for (BigDecimal expectedY : testYields) {
            BondPricingResult priced = BondPricer.price(icmaBond, new MarketDataSnapshot(settle, expectedY));
            BigDecimal fromClean = YieldCalculator.yieldFromCleanPrice(
                    icmaBond, settle, priced.cleanPrice(), null, CompoundingConvention.PERIODIC);
            BigDecimal fromDirty = YieldCalculator.yieldFromDirtyPrice(
                    icmaBond, settle, priced.dirtyPrice(), null, CompoundingConvention.PERIODIC);

            assertClose(expectedY, fromClean, YIELD_TOLERANCE);
            assertClose(expectedY, fromDirty, YIELD_TOLERANCE);
        }

        // Irregular stub bond with ANNUAL compounding
        Bond stubBond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 3, 1))
                .firstCouponDate(LocalDate.of(2025, 6, 15))
                .maturityDate(LocalDate.of(2026, 6, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();
        BondPricingResult stubPriced = BondPricer.price(stubBond,
                new MarketDataSnapshot(LocalDate.of(2025, 4, 1), new BigDecimal("0.055"),
                        null, CompoundingConvention.ANNUAL));
        BigDecimal stubYtm = YieldCalculator.yieldFromCleanPrice(
                stubBond, LocalDate.of(2025, 4, 1), stubPriced.cleanPrice(),
                null, CompoundingConvention.ANNUAL);
        assertClose(new BigDecimal("0.055"), stubYtm, YIELD_TOLERANCE);
    }

    @Test
    void solvesHighTargetPriceNearPeriodicLowerDomainBoundary() {
        // 1Y 6% semi-annual, Face=1000, 30/360 US, m=2: at y=-1.90, P = 412600 (> sum(CF) = 1060)
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2026, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        BigDecimal ytm = YieldCalculator.yieldFromDirtyPrice(
                bond, LocalDate.of(2025, 1, 15),
                new BigDecimal("412600"), 2, CompoundingConvention.PERIODIC);
        assertClose(new BigDecimal("-1.90"), ytm, YIELD_TOLERANCE);
    }

    @Test
    void handlesNegativeCouponNoRootAndNonMonotonicPositivePriceRoot() {
        // 0 roots: 1Y annual, couponRate = -1.10 => CF1 = -100, targetPrice = 1000 has no root
        Bond noRootBond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("-1.10"))
                .issueDate(LocalDate.of(2025, 1, 1))
                .maturityDate(LocalDate.of(2026, 1, 1))
                .couponFrequency(CouponFrequency.ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();
        assertThrows(BondValidationException.class, () -> YieldCalculator.yieldFromDirtyPrice(
                noRootBond, LocalDate.of(2025, 1, 1),
                new BigDecimal("1000"), null, CompoundingConvention.PERIODIC));

        // Non-monotonic negative coupon: 2Y annual, couponRate = -0.60 => CF1 = -600, CF2 = 400
        // P(y) < 0 for y > 1/3 and rises to +inf as y -> -1+; root for P = 1000 exists in (-1, 1/3)
        Bond nonMonotonic = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("-0.60"))
                .issueDate(LocalDate.of(2025, 1, 1))
                .maturityDate(LocalDate.of(2027, 1, 1))
                .couponFrequency(CouponFrequency.ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        BigDecimal solvedY = YieldCalculator.yieldFromDirtyPrice(
                nonMonotonic, LocalDate.of(2025, 1, 1),
                new BigDecimal("1000"), null, CompoundingConvention.PERIODIC);
        BondPricingResult check = BondPricer.price(nonMonotonic,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 1), solvedY));
        assertClose(new BigDecimal("1000"), check.dirtyPrice(), PRICE_TOLERANCE);
    }

    @Test
    void rejectsNonPositiveTargetPrices() {
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.05"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2030, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        assertThrows(BondValidationException.class, () -> YieldCalculator.yieldFromCleanPrice(
                bond, LocalDate.of(2025, 1, 15), BigDecimal.ZERO, null, CompoundingConvention.PERIODIC));
        assertThrows(BondValidationException.class, () -> YieldCalculator.yieldFromDirtyPrice(
                bond, LocalDate.of(2025, 1, 15), new BigDecimal("-10"), null, CompoundingConvention.PERIODIC));
    }

    private static void assertClose(BigDecimal expected, BigDecimal actual, BigDecimal tol) {
        BigDecimal diff = expected.subtract(actual).abs();
        if (diff.compareTo(tol) > 0) {
            throw new AssertionError("Expected " + expected + " but got " + actual + " (diff=" + diff + ")");
        }
    }
}
