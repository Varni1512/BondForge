package com.yubi.bondforge.core.daycount;

import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.validation.BondValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DayCountCalculatorTest {

    private static final BigDecimal TOLERANCE = new BigDecimal("1E-30");

    @Test
    void act360AndAct365FixedNormalAndLeapBoundary() {
        DayCountCalculator act360 = DayCountCalculators.forConvention(DayCountConvention.ACT_360);
        DayCountCalculator act365 = DayCountCalculators.forConvention(DayCountConvention.ACT_365_FIXED);

        LocalDate start = LocalDate.of(2025, 1, 1);
        LocalDate end = LocalDate.of(2025, 7, 1); // 181 days
        assertClose(new BigDecimal("0.5027777777777777777777777777777778"), act360.yearFraction(start, end));
        assertClose(new BigDecimal("0.4958904109589041095890410958904110"), act365.yearFraction(start, end));

        // Leap boundary: 2024-02-28 to 2024-03-01 = 2 days
        LocalDate leapStart = LocalDate.of(2024, 2, 28);
        LocalDate leapEnd = LocalDate.of(2024, 3, 1);
        assertClose(new BigDecimal("2").divide(BigDecimal.valueOf(360), DayCountCalculator.MC),
                act360.yearFraction(leapStart, leapEnd));
        assertClose(new BigDecimal("2").divide(BigDecimal.valueOf(365), DayCountCalculator.MC),
                act365.yearFraction(leapStart, leapEnd));
    }

    @Test
    void actActIsdaAcrossLeapAndNonLeapYears() {
        DayCountCalculator isda = DayCountCalculators.forConvention(DayCountConvention.ACT_ACT_ISDA);

        // 184 days in 2024 (366) + 90 days in 2025 (365)
        BigDecimal dcf = isda.yearFraction(LocalDate.of(2024, 7, 1), LocalDate.of(2025, 4, 1));
        assertClose(new BigDecimal("0.7493075829029118946028894378321731"), dcf);

        // Full multi-year span: 2023-01-01 to 2026-01-01 = 3.0
        assertClose(new BigDecimal("3"),
                isda.yearFraction(LocalDate.of(2023, 1, 1), LocalDate.of(2026, 1, 1)));
    }

    @Test
    void actActIcmaRegularAndShortStub() {
        DayCountCalculator icma = DayCountCalculators.forConvention(DayCountConvention.ACT_ACT_ICMA);

        // Regular semi-annual period spanning leap day: 2024-02-15 to 2024-08-15 (182 days)
        DayCountContext regCtx = DayCountContext.of(
                CouponFrequency.SEMI_ANNUAL,
                new ReferencePeriod(LocalDate.of(2024, 2, 15), LocalDate.of(2024, 8, 15)));
        assertClose(new BigDecimal("0.5"),
                icma.yearFraction(LocalDate.of(2024, 2, 15), LocalDate.of(2024, 8, 15), regCtx));

        // Short first stub: 2025-03-01 to 2025-06-15 (106 days), notional ref [2024-12-15, 2025-06-15] (182 days)
        DayCountContext shortCtx = DayCountContext.of(
                CouponFrequency.SEMI_ANNUAL,
                new ReferencePeriod(LocalDate.of(2024, 12, 15), LocalDate.of(2025, 6, 15)));
        assertClose(new BigDecimal("0.2912087912087912087912087912087912"),
                icma.yearFraction(LocalDate.of(2025, 3, 1), LocalDate.of(2025, 6, 15), shortCtx));
    }

    @Test
    void actActIcmaInitialAndMaturityAnchoredFinalLongStubs() {
        DayCountCalculator icma = DayCountCalculators.forConvention(DayCountConvention.ACT_ACT_ICMA);

        // Initial long stub: 2024-11-01 to 2025-06-15 (anchored backward from firstCouponDate 2025-06-15)
        DayCountContext initialLongCtx = DayCountContext.of(
                CouponFrequency.SEMI_ANNUAL,
                List.of(
                        new ReferencePeriod(LocalDate.of(2024, 6, 15), LocalDate.of(2024, 12, 15)),
                        new ReferencePeriod(LocalDate.of(2024, 12, 15), LocalDate.of(2025, 6, 15))
                ));
        assertClose(new BigDecimal("0.6202185792349726775956284153005464"),
                icma.yearFraction(LocalDate.of(2024, 11, 1), LocalDate.of(2025, 6, 15), initialLongCtx));

        // Final long stub with EOM=true: 2023-07-15 to 2024-08-31
        // Reference periods anchored BACKWARD from maturityDate (2024-08-31) with EOM
        DayCountContext finalLongCtx = DayCountContext.of(
                CouponFrequency.SEMI_ANNUAL,
                List.of(
                        new ReferencePeriod(LocalDate.of(2023, 2, 28), LocalDate.of(2023, 8, 31)),
                        new ReferencePeriod(LocalDate.of(2023, 8, 31), LocalDate.of(2024, 2, 29)),
                        new ReferencePeriod(LocalDate.of(2024, 2, 29), LocalDate.of(2024, 8, 31))
                ));
        assertClose(new BigDecimal("1.127717391304347826086956521739130"),
                icma.yearFraction(LocalDate.of(2023, 7, 15), LocalDate.of(2024, 8, 31), finalLongCtx));
    }

    @Test
    void thirty360UsFullFebEomAndThirtyE360() {
        DayCountCalculator us = DayCountCalculators.forConvention(DayCountConvention.THIRTY_360_US);
        DayCountCalculator euro = DayCountCalculators.forConvention(DayCountConvention.THIRTY_E_360);

        // Full Feb EOM in 30/360 US vs no Feb adjustment in 30E/360
        assertClose(new BigDecimal("30").divide(BigDecimal.valueOf(360), DayCountCalculator.MC),
                us.yearFraction(LocalDate.of(2024, 2, 29), LocalDate.of(2024, 3, 31)));
        assertClose(BigDecimal.ONE,
                us.yearFraction(LocalDate.of(2023, 2, 28), LocalDate.of(2024, 2, 29)));
        assertClose(new BigDecimal("31").divide(BigDecimal.valueOf(360), DayCountCalculator.MC),
                euro.yearFraction(LocalDate.of(2024, 2, 29), LocalDate.of(2024, 3, 31)));

        // 29th to 31st: 30/360 US leaves d2=31 (62/360), 30E/360 caps d2=30 (61/360)
        assertClose(new BigDecimal("62").divide(BigDecimal.valueOf(360), DayCountCalculator.MC),
                us.yearFraction(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 3, 31)));
        assertClose(new BigDecimal("61").divide(BigDecimal.valueOf(360), DayCountCalculator.MC),
                euro.yearFraction(LocalDate.of(2025, 1, 29), LocalDate.of(2025, 3, 31)));

        // 30th/31st to 31st: both yield 60/360
        assertClose(new BigDecimal("60").divide(BigDecimal.valueOf(360), DayCountCalculator.MC),
                us.yearFraction(LocalDate.of(2025, 1, 30), LocalDate.of(2025, 3, 31)));
        assertClose(new BigDecimal("60").divide(BigDecimal.valueOf(360), DayCountCalculator.MC),
                euro.yearFraction(LocalDate.of(2025, 1, 31), LocalDate.of(2025, 3, 31)));

        // Non-Feb d1 (31st) to Feb EOM d2 (29th): d1 becomes 30, d2 remains 29 => 29/360
        assertClose(new BigDecimal("29").divide(BigDecimal.valueOf(360), DayCountCalculator.MC),
                us.yearFraction(LocalDate.of(2024, 1, 31), LocalDate.of(2024, 2, 29)));
    }

    @Test
    void handlesZeroLengthDatesAndRejectsInvalidInputsFailFast() {
        LocalDate d = LocalDate.of(2025, 5, 15);
        DayCountContext icmaCtx = DayCountContext.of(
                CouponFrequency.SEMI_ANNUAL,
                new ReferencePeriod(LocalDate.of(2025, 1, 15), LocalDate.of(2025, 7, 15)));

        for (DayCountConvention conv : DayCountConvention.values()) {
            DayCountCalculator calc = DayCountCalculators.forConvention(conv);
            DayCountContext ctx = conv == DayCountConvention.ACT_ACT_ICMA ? icmaCtx : DayCountContext.empty();
            assertEquals(BigDecimal.ZERO, calc.yearFraction(d, d, ctx));
            assertThrows(BondValidationException.class, () -> calc.yearFraction(d.plusDays(1), d, ctx));
            assertThrows(BondValidationException.class, () -> calc.yearFraction(null, d, ctx));
            assertThrows(BondValidationException.class, () -> calc.yearFraction(d, null, ctx));
        }

        // ACT/ACT ICMA must fail fast when context is missing, zero-coupon, or incomplete
        DayCountCalculator icma = DayCountCalculators.forConvention(DayCountConvention.ACT_ACT_ICMA);
        assertThrows(BondValidationException.class, () -> icma.yearFraction(d, d.plusDays(10)));
        assertThrows(BondValidationException.class, () -> icma.yearFraction(d, d.plusDays(10),
                DayCountContext.of(CouponFrequency.ZERO_COUPON, new ReferencePeriod(d, d.plusMonths(6)))));
        assertThrows(BondValidationException.class, () -> icma.yearFraction(
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 8, 1), icmaCtx));
        assertThrows(BondValidationException.class, () -> new ReferencePeriod(d, d));

        // Non-contiguous / gapped reference periods
        DayCountContext gappedCtx = DayCountContext.of(
                CouponFrequency.SEMI_ANNUAL,
                List.of(
                        new ReferencePeriod(LocalDate.of(2025, 1, 15), LocalDate.of(2025, 7, 15)),
                        new ReferencePeriod(LocalDate.of(2025, 8, 1), LocalDate.of(2026, 1, 15))
                ));
        assertThrows(BondValidationException.class, () -> icma.yearFraction(
                LocalDate.of(2025, 1, 15), LocalDate.of(2026, 1, 15), gappedCtx));

        // Overlapping reference periods
        DayCountContext overlappingCtx = DayCountContext.of(
                CouponFrequency.SEMI_ANNUAL,
                List.of(
                        new ReferencePeriod(LocalDate.of(2025, 1, 15), LocalDate.of(2025, 7, 15)),
                        new ReferencePeriod(LocalDate.of(2025, 6, 1), LocalDate.of(2025, 12, 1))
                ));
        assertThrows(BondValidationException.class, () -> icma.yearFraction(
                LocalDate.of(2025, 1, 15), LocalDate.of(2025, 12, 1), overlappingCtx));
    }

    private static void assertClose(BigDecimal expected, BigDecimal actual) {
        BigDecimal diff = expected.subtract(actual).abs();
        if (diff.compareTo(TOLERANCE) > 0) {
            throw new AssertionError("Expected " + expected + " but got " + actual + " (diff=" + diff + ")");
        }
    }
}
