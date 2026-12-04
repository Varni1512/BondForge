package com.yubi.bondforge.core.pricing;

import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BondPricingResult;
import com.yubi.bondforge.core.domain.BondRiskMetrics;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import com.yubi.bondforge.core.validation.BondValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RiskAnalyticsCalculatorTest {

    private static final BigDecimal TOLERANCE = new BigDecimal("1E-27");

    @Test
    void matchesIndependent5YearSemiAnnualPeriodicReferenceMetrics() {
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2030, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        MarketDataSnapshot market = new MarketDataSnapshot(
                LocalDate.of(2025, 1, 15), new BigDecimal("0.05"), 2, CompoundingConvention.PERIODIC);

        BondRiskMetrics metrics = RiskAnalyticsCalculator.calculate(bond, market);

        assertClose(new BigDecimal("4.408407590492556385106559265031015"), metrics.macaulayDuration());
        assertClose(new BigDecimal("4.300885454139079400103960258566844"), metrics.modifiedDuration());
        assertClose(new BigDecimal("22.07904326352239160129436652773652"), metrics.convexity());
        assertClose(new BigDecimal("0.4489093796257245888767785911953680"), metrics.dv01());
        assertClose(new BigDecimal("0.04489093796257245888767785911953680"), metrics.dv01Per100());
    }

    @Test
    void matchesZeroCouponContinuousAndAnnualAnalytics() {
        Bond zero = Bond.builder()
                .isin("US0378331005")
                .faceValue(new BigDecimal("1000"))
                .couponRate(BigDecimal.ZERO)
                .issueDate(LocalDate.of(2025, 1, 1))
                .maturityDate(LocalDate.of(2027, 1, 1))
                .couponFrequency(CouponFrequency.ZERO_COUPON)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        // CONTINUOUS: MacDur = ModDur = T = 2, Convexity = T^2 = 4
        BondRiskMetrics cont = RiskAnalyticsCalculator.calculate(zero,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 1), new BigDecimal("0.06"), null, CompoundingConvention.CONTINUOUS));
        assertClose(new BigDecimal("2"), cont.macaulayDuration());
        assertClose(new BigDecimal("2"), cont.modifiedDuration());
        assertClose(new BigDecimal("4"), cont.convexity());
        assertTrue(cont.dv01().compareTo(BigDecimal.ZERO) > 0);

        // ANNUAL: MacDur = 2, ModDur = 2 / 1.06, Convexity = 2 * 3 / 1.06^2
        BondRiskMetrics annual = RiskAnalyticsCalculator.calculate(zero,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 1), new BigDecimal("0.06"), null, CompoundingConvention.ANNUAL));
        BigDecimal expectedMod = new BigDecimal("2").divide(new BigDecimal("1.06"), BigDecimalMath.MC);
        BigDecimal expectedConv = new BigDecimal("6").divide(
                new BigDecimal("1.06").pow(2, BigDecimalMath.MC), BigDecimalMath.MC);
        assertClose(new BigDecimal("2"), annual.macaulayDuration());
        assertClose(expectedMod, annual.modifiedDuration());
        assertClose(expectedConv, annual.convexity());
    }

    @Test
    void usesOneSidedFallbackForDv01AtPeriodicAndAnnualLowerBoundaries() {
        Bond zero = Bond.builder()
                .isin("US0378331005")
                .faceValue(new BigDecimal("1000"))
                .couponRate(BigDecimal.ZERO)
                .issueDate(LocalDate.of(2025, 1, 1))
                .maturityDate(LocalDate.of(2026, 1, 1))
                .couponFrequency(CouponFrequency.ZERO_COUPON)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();

        // PERIODIC m=2 at y = -1.99995 (y - 1bp = -2.00005 crosses -2)
        BondRiskMetrics periodicFallback = RiskAnalyticsCalculator.calculate(zero,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 1), new BigDecimal("-1.99995"), 2, CompoundingConvention.PERIODIC));
        assertClose(new BigDecimal("1422222222222.222222222222222222222"), periodicFallback.dv01());

        // ANNUAL at y = -0.99995 (y - 1bp = -1.00005 crosses -1)
        BondRiskMetrics annualFallback = RiskAnalyticsCalculator.calculate(zero,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 1), new BigDecimal("-0.99995"), null, CompoundingConvention.ANNUAL));
        assertClose(new BigDecimal("13333333.33333333333333333333333333"), annualFallback.dv01());
    }

    @Test
    void rejectsNullOrNonPositiveDirtyPrice() {
        assertThrows(BondValidationException.class, () -> RiskAnalyticsCalculator.macaulayDuration(null));
        assertThrows(BondValidationException.class, () -> RiskAnalyticsCalculator.convexity(null));

        // Negative-coupon bond with negative dirty price
        Bond neg = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("-1.10"))
                .issueDate(LocalDate.of(2025, 1, 1))
                .maturityDate(LocalDate.of(2026, 1, 1))
                .couponFrequency(CouponFrequency.ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .build();
        BondPricingResult negResult = BondPricer.price(neg,
                new MarketDataSnapshot(LocalDate.of(2025, 1, 1), new BigDecimal("0.05")));
        assertThrows(BondValidationException.class, () -> RiskAnalyticsCalculator.macaulayDuration(negResult));
    }

    private static void assertClose(BigDecimal expected, BigDecimal actual) {
        BigDecimal diff = expected.subtract(actual).abs();
        if (diff.compareTo(TOLERANCE) > 0) {
            throw new AssertionError("Expected " + expected + " but got " + actual + " (diff=" + diff + ")");
        }
    }
}
