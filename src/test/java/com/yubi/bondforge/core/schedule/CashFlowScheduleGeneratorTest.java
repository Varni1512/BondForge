package com.yubi.bondforge.core.schedule;

import com.yubi.bondforge.core.daycount.DayCountCalculator;
import com.yubi.bondforge.core.daycount.ReferencePeriod;
import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BusinessDayConvention;
import com.yubi.bondforge.core.domain.CashFlow;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.validation.BondValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CashFlowScheduleGeneratorTest {

    private static final BigDecimal TOLERANCE = new BigDecimal("1E-28");

    @Test
    void generatesRegularSemiAnnualScheduleWithPrincipalAtMaturity() {
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.05"))
                .issueDate(LocalDate.of(2024, 1, 15))
                .maturityDate(LocalDate.of(2026, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        List<CashFlow> schedule = CashFlowScheduleGenerator.generate(bond);
        assertEquals(4, schedule.size());

        for (int i = 0; i < schedule.size(); i++) {
            CashFlow cf = schedule.get(i);
            assertEquals(i + 1, cf.periodIndex());
            assertFalse(cf.stub());
            assertEquals(List.of(new ReferencePeriod(cf.accrualStartDate(), cf.accrualEndDate())),
                    cf.referencePeriods());
            assertClose(new BigDecimal("0.5"), cf.yearFraction());
            assertClose(new BigDecimal("25"), cf.couponAmount());
            if (i < schedule.size() - 1) {
                assertClose(BigDecimal.ZERO, cf.principalAmount());
                assertClose(new BigDecimal("25"), cf.totalAmount());
            } else {
                assertClose(new BigDecimal("1000"), cf.principalAmount());
                assertClose(new BigDecimal("1025"), cf.totalAmount());
            }
        }
    }

    @Test
    void preservesEndOfMonthAcrossLeapYearAndNonEomClampingRestoresAnchorDay() {
        // EOM=true: 2023-08-31 -> 2024-02-29 -> 2024-08-31 -> 2025-02-28
        Bond eomBond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("100"))
                .couponRate(new BigDecimal("0.04"))
                .issueDate(LocalDate.of(2023, 8, 31))
                .maturityDate(LocalDate.of(2025, 2, 28))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .endOfMonth(true)
                .build();

        List<CashFlow> eomSchedule = CashFlowScheduleGenerator.generate(eomBond);
        assertEquals(3, eomSchedule.size());
        assertEquals(LocalDate.of(2024, 2, 29), eomSchedule.get(0).accrualEndDate());
        assertEquals(LocalDate.of(2024, 8, 31), eomSchedule.get(1).accrualEndDate());
        assertEquals(LocalDate.of(2025, 2, 28), eomSchedule.get(2).accrualEndDate());
        eomSchedule.forEach(cf -> assertFalse(cf.stub()));

        // EOM=false with anchor day 30: 2023-08-30 -> 2024-02-29 (clamped) -> 2024-08-30 (restored!)
        Bond nonEomBond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("100"))
                .couponRate(new BigDecimal("0.04"))
                .issueDate(LocalDate.of(2023, 8, 30))
                .maturityDate(LocalDate.of(2024, 8, 30))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.THIRTY_360_US)
                .endOfMonth(false)
                .build();

        List<CashFlow> nonEomSchedule = CashFlowScheduleGenerator.generate(nonEomBond);
        assertEquals(2, nonEomSchedule.size());
        assertEquals(LocalDate.of(2024, 2, 29), nonEomSchedule.get(0).accrualEndDate());
        assertEquals(LocalDate.of(2024, 8, 30), nonEomSchedule.get(1).accrualEndDate());
        nonEomSchedule.forEach(cf -> assertFalse(cf.stub()));
    }

    @Test
    void backwardVsForwardDirectionOnNonAlignedDates() {
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 1, 1))
                .maturityDate(LocalDate.of(2026, 4, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        // BACKWARD: [2025-01-01, 2025-04-15) (initial stub), [2025-04-15, 2025-10-15), [2025-10-15, 2026-04-15)
        List<CashFlow> backward = CashFlowScheduleGenerator.generate(
                bond, ScheduleDirection.BACKWARD, HolidayCalendar.weekendOnly());
        assertEquals(3, backward.size());
        assertTrue(backward.get(0).stub());
        assertEquals(LocalDate.of(2025, 4, 15), backward.get(0).accrualEndDate());
        assertFalse(backward.get(1).stub());
        assertFalse(backward.get(2).stub());

        // FORWARD: [2025-01-01, 2025-07-01), [2025-07-01, 2026-01-01), [2026-01-01, 2026-04-15) (final stub)
        List<CashFlow> forward = CashFlowScheduleGenerator.generate(
                bond, ScheduleDirection.FORWARD, HolidayCalendar.weekendOnly());
        assertEquals(3, forward.size());
        assertFalse(forward.get(0).stub());
        assertFalse(forward.get(1).stub());
        assertTrue(forward.get(2).stub());
        assertEquals(LocalDate.of(2026, 1, 1), forward.get(2).accrualStartDate());
    }

    @Test
    void generatesLongInitialAndMaturityAnchoredFinalStubsWithIcmaReferencePeriods() {
        // Simultaneous initial long stub (2024-11-01..2025-06-15) and final long stub (2025-12-15..2026-09-01)
        // Wait: to keep interior regular [2025-06-15, 2025-12-15), penultimateCouponDate = 2025-12-15
        Bond bond = Bond.builder()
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

        List<CashFlow> schedule = CashFlowScheduleGenerator.generate(bond);
        assertEquals(3, schedule.size());

        // Period 1: Initial long stub [2024-11-01, 2025-06-15), 2 notional refs anchored backward from 2025-06-15
        CashFlow p1 = schedule.get(0);
        assertTrue(p1.stub());
        assertEquals(List.of(
                new ReferencePeriod(LocalDate.of(2024, 6, 15), LocalDate.of(2024, 12, 15)),
                new ReferencePeriod(LocalDate.of(2024, 12, 15), LocalDate.of(2025, 6, 15))
        ), p1.referencePeriods());
        // Exact DCF = 44/(2*183) + 182/(2*182) = 0.6202185792349726775956284153005464
        BigDecimal expectedYf1 = new BigDecimal("0.6202185792349726775956284153005464");
        assertClose(expectedYf1, p1.yearFraction());
        assertClose(new BigDecimal("60").multiply(expectedYf1, DayCountCalculator.MC), p1.couponAmount());

        // Period 2: Regular [2025-06-15, 2025-12-15)
        CashFlow p2 = schedule.get(1);
        assertFalse(p2.stub());
        assertClose(new BigDecimal("0.5"), p2.yearFraction());
        assertClose(new BigDecimal("30"), p2.couponAmount());

        // Period 3: Final long stub [2025-12-15, 2026-09-01), 2 notional refs anchored backward from 2026-09-01
        CashFlow p3 = schedule.get(2);
        assertTrue(p3.stub());
        assertEquals(List.of(
                new ReferencePeriod(LocalDate.of(2025, 9, 1), LocalDate.of(2026, 3, 1)),
                new ReferencePeriod(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 9, 1))
        ), p3.referencePeriods());
        // 2025-12-15..2026-03-01 = 76 days over 181 days; 2026-03-01..2026-09-01 = 184 days over 184 days
        BigDecimal expectedYf3 = new BigDecimal("76")
                .divide(BigDecimal.valueOf(2L * 181L), DayCountCalculator.MC)
                .add(new BigDecimal("0.5"), DayCountCalculator.MC);
        assertClose(expectedYf3, p3.yearFraction());
        assertClose(new BigDecimal("1000"), p3.principalAmount());
    }

    @Test
    void adjustsPaymentDatesForHolidaysAndHandlesZeroCouponBond() {
        HolidayCalendar calendar = HolidayCalendar.of(Set.of(LocalDate.of(2030, 1, 1)));
        Bond zero = Bond.builder()
                .isin("US0378331005")
                .faceValue(new BigDecimal("1000"))
                .couponRate(BigDecimal.ZERO)
                .issueDate(LocalDate.of(2025, 1, 1))
                .maturityDate(LocalDate.of(2030, 1, 1))
                .couponFrequency(CouponFrequency.ZERO_COUPON)
                .dayCountConvention(DayCountConvention.ACT_365_FIXED)
                .businessDayConvention(BusinessDayConvention.FOLLOWING)
                .build();

        List<CashFlow> schedule = CashFlowScheduleGenerator.generate(
                zero, ScheduleDirection.BACKWARD, calendar);
        assertEquals(1, schedule.size());
        CashFlow cf = schedule.get(0);
        assertEquals(LocalDate.of(2030, 1, 1), cf.accrualEndDate());
        assertEquals(LocalDate.of(2030, 1, 2), cf.paymentDate());
        assertClose(BigDecimal.ZERO, cf.couponAmount());
        assertClose(new BigDecimal("1000"), cf.principalAmount());
        assertClose(BigDecimal.ZERO, cf.yearFraction());
    }

    @Test
    void rejectsNullScheduleArguments() {
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.05"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2027, 1, 15))
                .couponFrequency(CouponFrequency.ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_365_FIXED)
                .build();

        assertThrows(BondValidationException.class,
                () -> CashFlowScheduleGenerator.generate(bond, null, HolidayCalendar.weekendOnly()));
        assertThrows(BondValidationException.class,
                () -> CashFlowScheduleGenerator.generate(bond, ScheduleDirection.BACKWARD, null));
    }

    @Test
    void alignedForwardAndBackwardSchedulesMatchAndForwardSimultaneousStubsWork() {
        Bond aligned = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.05"))
                .issueDate(LocalDate.of(2024, 1, 15))
                .maturityDate(LocalDate.of(2026, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        List<CashFlow> backward = CashFlowScheduleGenerator.generate(
                aligned, ScheduleDirection.BACKWARD, HolidayCalendar.weekendOnly());
        List<CashFlow> forward = CashFlowScheduleGenerator.generate(
                aligned, ScheduleDirection.FORWARD, HolidayCalendar.weekendOnly());
        assertEquals(backward, forward);

        // FORWARD generation with simultaneous explicit firstCouponDate and penultimateCouponDate
        Bond simultaneousStubs = Bond.builder()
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

        List<CashFlow> fwdStubs = CashFlowScheduleGenerator.generate(
                simultaneousStubs, ScheduleDirection.FORWARD, HolidayCalendar.weekendOnly());
        assertEquals(3, fwdStubs.size());
        assertTrue(fwdStubs.get(0).stub());
        assertEquals(LocalDate.of(2025, 6, 15), fwdStubs.get(0).accrualEndDate());
        assertFalse(fwdStubs.get(1).stub());
        assertTrue(fwdStubs.get(2).stub());
        assertEquals(LocalDate.of(2025, 12, 15), fwdStubs.get(2).accrualStartDate());
    }

    @Test
    void generatesShortInitialAndShortFinalStubsWithIcmaReferencePeriodsAndImmutableLists() {
        // Short initial stub [2025-03-01, 2025-06-15), regular [2025-06-15, 2025-12-15),
        // short final stub [2025-12-15, 2026-03-01)
        Bond bond = Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.06"))
                .issueDate(LocalDate.of(2025, 3, 1))
                .firstCouponDate(LocalDate.of(2025, 6, 15))
                .penultimateCouponDate(LocalDate.of(2025, 12, 15))
                .maturityDate(LocalDate.of(2026, 3, 1))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .build();

        List<CashFlow> schedule = CashFlowScheduleGenerator.generate(bond);
        assertEquals(3, schedule.size());

        // Short initial stub: 106 / (2 * 182)
        CashFlow initialStub = schedule.get(0);
        assertTrue(initialStub.stub());
        assertEquals(List.of(new ReferencePeriod(LocalDate.of(2024, 12, 15), LocalDate.of(2025, 6, 15))),
                initialStub.referencePeriods());
        assertClose(new BigDecimal("0.2912087912087912087912087912087912"), initialStub.yearFraction());

        // Short final stub: [2025-12-15, 2026-03-01) = 76 days, ref anchored backward from 2026-03-01: [2025-09-01, 2026-03-01) = 181 days
        CashFlow finalStub = schedule.get(2);
        assertTrue(finalStub.stub());
        assertEquals(List.of(new ReferencePeriod(LocalDate.of(2025, 9, 1), LocalDate.of(2026, 3, 1))),
                finalStub.referencePeriods());
        assertClose(new BigDecimal("76").divide(BigDecimal.valueOf(2L * 181L), DayCountCalculator.MC),
                finalStub.yearFraction());

        // Returned schedule and referencePeriods lists must be immutable
        assertThrows(UnsupportedOperationException.class, () -> schedule.add(initialStub));
        assertThrows(UnsupportedOperationException.class, () -> initialStub.referencePeriods().clear());
    }

    private static void assertClose(BigDecimal expected, BigDecimal actual) {
        BigDecimal diff = expected.subtract(actual).abs();
        if (diff.compareTo(TOLERANCE) > 0) {
            throw new AssertionError("Expected " + expected + " but got " + actual + " (diff=" + diff + ")");
        }
    }
}
