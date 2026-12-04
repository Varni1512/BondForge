package com.yubi.bondforge.core.schedule;

import com.yubi.bondforge.core.daycount.DayCountCalculator;
import com.yubi.bondforge.core.daycount.DayCountCalculators;
import com.yubi.bondforge.core.daycount.DayCountContext;
import com.yubi.bondforge.core.daycount.ReferencePeriod;
import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.CashFlow;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.validation.BondValidationException;
import com.yubi.bondforge.core.validation.TermSheetValidator;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Generates deterministic fixed-income cash-flow schedules supporting:
 * <ul>
 *   <li>Backward and forward schedule generation</li>
 *   <li>End-of-month (EOM) alignment across leap years</li>
 *   <li>Short and long initial/final stubs (including simultaneous stubs)</li>
 *   <li>ACT/ACT ICMA notional {@link ReferencePeriod} generation</li>
 *   <li>Business-day payment date adjustments with pluggable {@link HolidayCalendar}</li>
 *   <li>Zero-coupon single-redemption schedules</li>
 * </ul>
 */
public final class CashFlowScheduleGenerator {

    private static final MathContext MC = DayCountCalculator.MC;

    private CashFlowScheduleGenerator() {
    }

    public static List<CashFlow> generate(Bond bond) {
        return generate(bond, ScheduleDirection.BACKWARD, HolidayCalendar.weekendOnly());
    }

    public static List<CashFlow> generate(
            Bond bond,
            ScheduleDirection direction,
            HolidayCalendar calendar
    ) {
        TermSheetValidator.validateBond(bond);
        if (direction == null) {
            throw new BondValidationException("ScheduleDirection must not be null");
        }
        if (calendar == null) {
            throw new BondValidationException("HolidayCalendar must not be null");
        }

        if (bond.couponFrequency() == CouponFrequency.ZERO_COUPON) {
            LocalDate payDate = BusinessDayAdjuster.adjust(
                    bond.maturityDate(), bond.businessDayConvention(), calendar);
            return List.of(new CashFlow(
                    1,
                    bond.issueDate(),
                    bond.maturityDate(),
                    payDate,
                    BigDecimal.ZERO,
                    bond.faceValue(),
                    bond.faceValue(),
                    BigDecimal.ZERO,
                    false,
                    List.of()
            ));
        }

        List<LocalDate> boundaries = buildDateBoundaries(bond, direction);
        int monthsPerPeriod = bond.couponFrequency().getMonthsPerPeriod();
        DayCountCalculator dayCountCalculator =
                DayCountCalculators.forConvention(bond.dayCountConvention());

        List<CashFlow> schedule = new ArrayList<>(boundaries.size() - 1);
        for (int i = 0; i < boundaries.size() - 1; i++) {
            LocalDate start = boundaries.get(i);
            LocalDate end = boundaries.get(i + 1);
            boolean isLast = (i == boundaries.size() - 2);
            boolean isStub = isStubPeriod(start, end, monthsPerPeriod, bond.endOfMonth());

            List<ReferencePeriod> referencePeriods = isStub
                    ? buildStubReferencePeriods(start, end, monthsPerPeriod, bond.endOfMonth())
                    : List.of(new ReferencePeriod(start, end));

            DayCountContext context = DayCountContext.of(bond.couponFrequency(), referencePeriods);
            BigDecimal yearFraction = dayCountCalculator.yearFraction(start, end, context);
            BigDecimal couponAmount = bond.faceValue()
                    .multiply(bond.couponRate(), MC)
                    .multiply(yearFraction, MC);
            BigDecimal principalAmount = isLast ? bond.faceValue() : BigDecimal.ZERO;
            BigDecimal totalAmount = couponAmount.add(principalAmount, MC);
            LocalDate paymentDate = BusinessDayAdjuster.adjust(
                    end, bond.businessDayConvention(), calendar);

            schedule.add(new CashFlow(
                    i + 1,
                    start,
                    end,
                    paymentDate,
                    couponAmount,
                    principalAmount,
                    totalAmount,
                    yearFraction,
                    isStub,
                    referencePeriods
            ));
        }

        return Collections.unmodifiableList(schedule);
    }

    private static List<LocalDate> buildDateBoundaries(Bond bond, ScheduleDirection direction) {
        int monthsPerPeriod = bond.couponFrequency().getMonthsPerPeriod();
        boolean eom = bond.endOfMonth();

        if (direction == ScheduleDirection.BACKWARD) {
            LocalDate anchorEnd = bond.penultimateCouponDate() != null
                    ? bond.penultimateCouponDate()
                    : bond.maturityDate();
            LocalDate stopStart = bond.firstCouponDate() != null
                    ? bond.firstCouponDate()
                    : bond.issueDate();
            int anchorDay = anchorEnd.getDayOfMonth();

            List<LocalDate> reversed = new ArrayList<>();
            if (bond.penultimateCouponDate() != null) {
                reversed.add(bond.maturityDate());
            }
            reversed.add(anchorEnd);

            int step = 1;
            while (true) {
                LocalDate candidate = stepMonths(anchorEnd, -step * monthsPerPeriod, eom, anchorDay);
                if (!candidate.isAfter(stopStart)) {
                    break;
                }
                reversed.add(candidate);
                step++;
            }

            if (bond.firstCouponDate() != null
                    && !reversed.get(reversed.size() - 1).equals(bond.firstCouponDate())) {
                reversed.add(bond.firstCouponDate());
            }
            if (!reversed.get(reversed.size() - 1).equals(bond.issueDate())) {
                reversed.add(bond.issueDate());
            }

            Collections.reverse(reversed);
            return reversed;
        }

        // FORWARD generation
        LocalDate anchorStart = bond.firstCouponDate() != null
                ? bond.firstCouponDate()
                : bond.issueDate();
        LocalDate stopEnd = bond.penultimateCouponDate() != null
                ? bond.penultimateCouponDate()
                : bond.maturityDate();
        int anchorDay = anchorStart.getDayOfMonth();

        List<LocalDate> forward = new ArrayList<>();
        if (bond.firstCouponDate() != null) {
            forward.add(bond.issueDate());
        }
        forward.add(anchorStart);

        int step = 1;
        while (true) {
            LocalDate candidate = stepMonths(anchorStart, step * monthsPerPeriod, eom, anchorDay);
            if (!candidate.isBefore(stopEnd)) {
                break;
            }
            forward.add(candidate);
            step++;
        }

        if (bond.penultimateCouponDate() != null
                && !forward.get(forward.size() - 1).equals(bond.penultimateCouponDate())) {
            forward.add(bond.penultimateCouponDate());
        }
        if (!forward.get(forward.size() - 1).equals(bond.maturityDate())) {
            forward.add(bond.maturityDate());
        }

        return forward;
    }

    /**
     * Generates contiguous notional {@link ReferencePeriod}s backward from {@code periodEnd}
     * until {@code periodStart} is covered, supporting both short and long stubs.
     */
    private static List<ReferencePeriod> buildStubReferencePeriods(
            LocalDate periodStart,
            LocalDate periodEnd,
            int monthsPerPeriod,
            boolean eom
    ) {
        int anchorDay = periodEnd.getDayOfMonth();
        List<ReferencePeriod> reversedRefs = new ArrayList<>();
        LocalDate currEnd = periodEnd;
        int step = 1;

        while (currEnd.isAfter(periodStart)) {
            LocalDate prevStart = stepMonths(periodEnd, -step * monthsPerPeriod, eom, anchorDay);
            reversedRefs.add(new ReferencePeriod(prevStart, currEnd));
            currEnd = prevStart;
            step++;
        }

        Collections.reverse(reversedRefs);
        return List.copyOf(reversedRefs);
    }

    private static LocalDate stepMonths(LocalDate base, int deltaMonths, boolean eom, int anchorDay) {
        LocalDate shifted = base.plusMonths(deltaMonths);
        YearMonth ym = YearMonth.from(shifted);
        if (eom) {
            return ym.atEndOfMonth();
        }
        int day = Math.min(anchorDay, ym.lengthOfMonth());
        return ym.atDay(day);
    }

    private static boolean isStubPeriod(LocalDate start, LocalDate end, int monthsPerPeriod, boolean eom) {
        LocalDate expectedEnd = stepMonths(start, monthsPerPeriod, eom, start.getDayOfMonth());
        if (expectedEnd.equals(end)) {
            return false;
        }
        LocalDate expectedStart = stepMonths(end, -monthsPerPeriod, eom, end.getDayOfMonth());
        return !expectedStart.equals(start);
    }
}
