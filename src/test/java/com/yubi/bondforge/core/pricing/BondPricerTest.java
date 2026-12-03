package com.yubi.bondforge.core.pricing;

import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BondPricingResult;
import com.yubi.bondforge.core.domain.BusinessDayConvention;
import com.yubi.bondforge.core.domain.CashFlowPresentValue;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import com.yubi.bondforge.core.schedule.HolidayCalendar;
import com.yubi.bondforge.core.schedule.ScheduleDirection;
import com.yubi.bondforge.core.validation.BondValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BondPricerTest {

    private static final BigDecimal TOLERANCE = new BigDecimal("1E-28");

    @Test
    void matchesIndependentlyVerifiedMidPeriodActActIcmaExample() {
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2027, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        MarketDataSnapshot market = new MarketDataSnapshot(
                LocalDate.of(2025, 4, 15), new BigDecimal("0.05"));

        BondPricingResult result = BondPricer.price(bond, market);

        assertEquals(4, result.cashFlowPresentValues().size());
        assertClose(new BigDecimal("14.91712707182320441988950276243094"), result.accruedInterest());
        assertClose(new BigDecimal("1031.396023948946317397478770955274"), result.dirtyPrice());
        assertClose(new BigDecimal("1016.478896877123112977589268192843"), result.cleanPrice());
        assertClose(new BigDecimal("103.1396023948946317397478770955274"), result.dirtyPricePer100());
        assertClose(new BigDecimal("101.6478896877123112977589268192843"), result.cleanPricePer100());
        assertClose(result.dirtyPrice(), result.cleanPrice().add(result.accruedInterest(), BigDecimalMath.MC));

        // Verify individual cash-flow PVs sum to dirtyPrice
        BigDecimal pvSum = BigDecimal.ZERO;
        for (CashFlowPresentValue pv : result.cashFlowPresentValues()) {
            pvSum = pvSum.add(pv.presentValue(), BigDecimalMath.MC);
        }
        assertClose(result.dirtyPrice(), pvSum);
        assertClose(new BigDecimal("29.629866728841423552"),
                result.cashFlowPresentValues().get(0).presentValue().setScale(18, java.math.RoundingMode.HALF_UP));
        assertClose(new BigDecimal("944.656836457793048333"),
                result.cashFlowPresentValues().get(3).presentValue().setScale(18, java.math.RoundingMode.HALF_UP));
    }

    @Test
    void matchesClosedForm5YearSemiAnnualAndParBondOnCouponDate() {
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2030, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        BondPricingResult onIssue = BondPricer.price(
                bond, new MarketDataSnapshot(LocalDate.of(2025, 1, 15), new BigDecimal("0.05")));
        assertClose(new BigDecimal("1043.760319654854674511162907013381"), onIssue.dirtyPrice());
        assertClose(BigDecimal.ZERO, onIssue.accruedInterest());

        BondPricingResult parOnCoupon = BondPricer.price(
                bond, new MarketDataSnapshot(LocalDate.of(2026, 1, 15), new BigDecimal("0.06")));
        assertEquals(8, parOnCoupon.cashFlowPresentValues().size());
        assertClose(new BigDecimal("1000"), parOnCoupon.cleanPrice());
        assertClose(new BigDecimal("1000"), parOnCoupon.dirtyPrice());
        assertClose(BigDecimal.ZERO, parOnCoupon.accruedInterest());
        assertClose(new BigDecimal("100"), parOnCoupon.cleanPricePer100());
    }

    @Test
    void supportsAllCouponFrequenciesAndZeroYield() {
        CouponFrequency[] freqs = {
                CouponFrequency.ANNUAL,
                CouponFrequency.SEMI_ANNUAL,
                CouponFrequency.QUARTERLY,
                CouponFrequency.MONTHLY
        };
        for (CouponFrequency freq : freqs) {
            Bond bond = Bond.builder()
                    .isin("US912828ZT04")
                    .faceValue(new BigDecimal("500"))
                    .couponRate(new BigDecimal("0.06"))
                    .issueDate(LocalDate.of(2025, 1, 15))
                    .maturityDate(LocalDate.of(2027, 1, 15))
                    .couponFrequency(freq)
                    .dayCountConvention(DayCountConvention.THIRTY_360_US)
                    .build();

            BondPricingResult par = BondPricer.price(
                    bond, new MarketDataSnapshot(LocalDate.of(2025, 1, 15), new BigDecimal("0.06")));
            assertClose(new BigDecimal("500"), par.cleanPrice());
            assertClose(new BigDecimal("100"), par.cleanPricePer100());

            // At zero yield, dirtyPrice == undiscounted sum of future cash flows = 500 + 2 * 30 = 560
            BondPricingResult zeroYield = BondPricer.price(
                    bond, new MarketDataSnapshot(LocalDate.of(2025, 1, 15), BigDecimal.ZERO));
            assertClose(new BigDecimal("560"), zeroYield.dirtyPrice());
        }
    }

    @Test
    void distinguishesPeriodicAnnualAndContinuousCompounding() {
        Bond bond = Bond.builder()
                .isin("US0378331005")
                .faceValue(new BigDecimal("1000"))
                .couponRate(BigDecimal.ZERO)
                .issueDate(LocalDate.of(2025, 1, 1))
                .maturityDate(LocalDate.of(2027, 1, 1))
                .couponFrequency(CouponFrequency.ZERO_COUPON)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        LocalDate settle = LocalDate.of(2025, 1, 1);
        BigDecimal yield = new BigDecimal("0.06");

        // PERIODIC (m=2): 1000 * 1.03^-4
        BondPricingResult periodic = BondPricer.price(bond,
                new MarketDataSnapshot(settle, yield, 2, CompoundingConvention.PERIODIC));
        assertClose(new BigDecimal("888.4870479156889051805822826033676"), periodic.dirtyPrice());

        // ANNUAL: 1000 * 1.06^-2
        BondPricingResult annual = BondPricer.price(bond,
                new MarketDataSnapshot(settle, yield, null, CompoundingConvention.ANNUAL));
        BigDecimal expectedAnnual = new BigDecimal("1000").divide(
                new BigDecimal("1.06").pow(2, BigDecimalMath.MC), BigDecimalMath.MC);
        assertClose(expectedAnnual, annual.dirtyPrice());

        // CONTINUOUS: 1000 * exp(-0.12)
        BondPricingResult continuous = BondPricer.price(bond,
                new MarketDataSnapshot(settle, yield, null, CompoundingConvention.CONTINUOUS));
        assertClose(new BigDecimal("1000").multiply(
                BigDecimalMath.exp(new BigDecimal("-0.12")), BigDecimalMath.MC), continuous.dirtyPrice());

        // Continuous < Periodic(m=2) < Annual for same positive nominal rate
        assertTrue(continuous.dirtyPrice().compareTo(periodic.dirtyPrice()) < 0);
        assertTrue(periodic.dirtyPrice().compareTo(annual.dirtyPrice()) < 0);
    }

    @Test
    void handlesZeroCouponNegativeYieldAndIrregularStubSchedule() {
        Bond zero = Bond.builder()
                .isin("US0378331005")
                .faceValue(new BigDecimal("1000"))
                .couponRate(BigDecimal.ZERO)
                .issueDate(LocalDate.of(2025, 1, 1))
                .maturityDate(LocalDate.of(2027, 1, 1))
                .couponFrequency(CouponFrequency.ZERO_COUPON)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        BondPricingResult negYield = BondPricer.price(zero,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 1), new BigDecimal("-0.005"), 2));
        assertClose(new BigDecimal("1010.062813872676831307299489143873"), negYield.dirtyPrice());

        // Irregular schedule with initial + final long stubs
        Bond stubBond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2024, 11, 1))
                .firstCouponDate(LocalDate.of(2025, 6, 15))
                .penultimateCouponDate(LocalDate.of(2025, 12, 15))
                .maturityDate(LocalDate.of(2026, 9, 1))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        // Settlement inside initial long stub: 2025-01-15
        BondPricingResult stubResult = BondPricer.price(stubBond,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 15), new BigDecimal("0.05")));
        assertEquals(3, stubResult.cashFlowPresentValues().size());
        assertClose(stubResult.dirtyPrice(),
                stubResult.cleanPrice().add(stubResult.accruedInterest(), BigDecimalMath.MC));
        // Final stub cumulative tau must exceed 1.5 years (since final stub itself is ~0.71 years)
        assertTrue(stubResult.cashFlowPresentValues().get(2).yearFractionFromSettle()
                .compareTo(new BigDecimal("1.5")) > 0);
    }

    @Test
    void excludesFlowWhenAccrualEndDateIsOnOrBeforeSettlementEvenIfPaymentRollsForward() {
        // 2025-11-30 is Sunday; FOLLOWING rolls paymentDate to Monday 2025-12-01.
        // Settling on 2025-11-30 must still exclude the 2025-11-30 coupon.
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.05"))
                .issueDate(LocalDate.of(2024, 11, 30))
                .maturityDate(LocalDate.of(2026, 11, 30))
                .couponFrequency(CouponFrequency.ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_365_FIXED)
                .businessDayConvention(BusinessDayConvention.FOLLOWING)
                .build();

        BondPricingResult result = BondPricer.price(
                bond,
                new MarketDataSnapshot(LocalDate.of(2025, 11, 30), new BigDecimal("0.05")),
                ScheduleDirection.BACKWARD,
                HolidayCalendar.weekendOnly());

        assertEquals(1, result.cashFlowPresentValues().size());
        assertEquals(LocalDate.of(2026, 11, 30),
                result.cashFlowPresentValues().get(0).cashFlow().accrualEndDate());
        assertClose(BigDecimal.ZERO, result.accruedInterest());
    }

    @Test
    void rejectsInvalidZeroCouponAndDerivedYieldCombinations() {
        Bond zeroWithoutIcma = Bond.builder()
                .isin("US0378331005")
                .faceValue(new BigDecimal("1000"))
                .couponRate(BigDecimal.ZERO)
                .issueDate(LocalDate.of(2025, 1, 1))
                .maturityDate(LocalDate.of(2027, 1, 1))
                .couponFrequency(CouponFrequency.ZERO_COUPON)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        // PERIODIC without explicit compoundingFrequency on ZERO_COUPON
        assertThrows(BondValidationException.class, () -> BondPricer.price(
                zeroWithoutIcma,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 1), new BigDecimal("0.05"))));

        // ZERO_COUPON with ACT_ACT_ICMA
        Bond zeroIcma = Bond.builder()
                .isin("US0378331005")
                .faceValue(new BigDecimal("1000"))
                .couponRate(BigDecimal.ZERO)
                .issueDate(LocalDate.of(2025, 1, 1))
                .maturityDate(LocalDate.of(2027, 1, 1))
                .couponFrequency(CouponFrequency.ZERO_COUPON)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();
        assertThrows(BondValidationException.class, () -> BondPricer.price(
                zeroIcma,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 1), new BigDecimal("0.05"), 2)));

        // Derived frequency (SEMI_ANNUAL -> 2) with yield = -2.0 => 1 + (-2.0)/2 = 0
        Bond couponBond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.05"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2027, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();
        assertThrows(BondValidationException.class, () -> BondPricer.price(
                couponBond,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 15), new BigDecimal("-2.0"))));
    }

    @Test
    void pricesCouponBearingBondUnderAnnualAndContinuousCompounding() {
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2026, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        LocalDate settle = LocalDate.of(2025, 1, 15);
        BigDecimal yield = new BigDecimal("0.05");

        BondPricingResult annual = BondPricer.price(bond,
                new MarketDataSnapshot(settle, yield, null, CompoundingConvention.ANNUAL));
        assertClose(new BigDecimal("1010.229383140836947761583920039584"), annual.dirtyPrice());

        BondPricingResult continuous = BondPricer.price(bond,
                new MarketDataSnapshot(settle, yield, null, CompoundingConvention.CONTINUOUS));
        assertClose(new BigDecimal("1009.025604596585409422977672087426"), continuous.dirtyPrice());
    }

    @Test
    void pricesIrregularShortStubBondAgainstIndependentCalculation() {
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

        BondPricingResult result = BondPricer.price(stubBond,
                new MarketDataSnapshot(LocalDate.of(2025, 4, 1), new BigDecimal("0.05")));

        assertClose(new BigDecimal("5"), result.accruedInterest());
        assertClose(new BigDecimal("1016.597995231375032079337310105119"), result.dirtyPrice());
        assertClose(new BigDecimal("1011.597995231375032079337310105119"), result.cleanPrice());
    }

    @Test
    void pricesCouponBearingBondWithNegativeYieldAndNegativeCouponRate() {
        Bond posCoupon = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2026, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        BondPricingResult negYieldResult = BondPricer.price(posCoupon,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 15), new BigDecimal("-0.01")));
        assertClose(new BigDecimal("1070.528522007020024746849827024570"), negYieldResult.dirtyPrice());

        Bond negCoupon = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("-0.01"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2026, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        BondPricingResult negCouponResult = BondPricer.price(negCoupon,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 15), new BigDecimal("0.04")));
        assertClose(new BigDecimal("951.4609765474817377931564782775855"), negCouponResult.dirtyPrice());
    }

    @Test
    void comparesAct360AndAct365FixedAcrossLeapYear() {
        Bond act360Bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2024, 1, 1))
                .maturityDate(LocalDate.of(2025, 1, 1))
                .couponFrequency(CouponFrequency.ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_360)
                .build();

        Bond act365Bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2024, 1, 1))
                .maturityDate(LocalDate.of(2025, 1, 1))
                .couponFrequency(CouponFrequency.ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_365_FIXED)
                .build();

        MarketDataSnapshot market = new MarketDataSnapshot(
                LocalDate.of(2024, 1, 1), new BigDecimal("0.05"));

        BondPricingResult r360 = BondPricer.price(act360Bond, market);
        BondPricingResult r365 = BondPricer.price(act365Bond, market);

        assertClose(new BigDecimal("1009.654836151175873183749138607838"), r360.dirtyPrice());
        assertClose(new BigDecimal("1009.545408643572139926276421445006"), r365.dirtyPrice());
    }

    private static void assertClose(BigDecimal expected, BigDecimal actual) {
        BigDecimal diff = expected.subtract(actual).abs();
        if (diff.compareTo(TOLERANCE) > 0) {
            throw new AssertionError("Expected " + expected + " but got " + actual + " (diff=" + diff + ")");
        }
    }
}
