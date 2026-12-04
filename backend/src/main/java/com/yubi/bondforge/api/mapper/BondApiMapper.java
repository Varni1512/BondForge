package com.yubi.bondforge.api.mapper;

import com.yubi.bondforge.api.dto.BondPriceResponse;
import com.yubi.bondforge.api.dto.BondTermSheetRequest;
import com.yubi.bondforge.api.dto.CashFlowPresentValueResponse;
import com.yubi.bondforge.api.dto.PriceBondRequest;
import com.yubi.bondforge.api.dto.RiskAnalyticsRequest;
import com.yubi.bondforge.api.dto.RiskAnalyticsResponse;
import com.yubi.bondforge.api.dto.ScheduleOptionsRequest;
import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BondPricingResult;
import com.yubi.bondforge.core.domain.BondRiskMetrics;
import com.yubi.bondforge.core.domain.BusinessDayConvention;
import com.yubi.bondforge.core.domain.CashFlow;
import com.yubi.bondforge.core.domain.CashFlowPresentValue;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import com.yubi.bondforge.core.schedule.HolidayCalendar;
import com.yubi.bondforge.core.schedule.ScheduleDirection;

import java.util.List;

/**
 * Maps between REST API DTOs and pure Java core domain models without introducing
 * Spring dependencies into the core engine.
 */
public final class BondApiMapper {

    private BondApiMapper() {
    }

    public static Bond toDomain(BondTermSheetRequest req) {
        return new Bond(
                req.isin(),
                req.faceValue(),
                req.couponRate(),
                req.issueDate(),
                req.maturityDate(),
                req.firstCouponDate(),
                req.penultimateCouponDate(),
                req.couponFrequency(),
                req.dayCountConvention(),
                req.businessDayConvention() != null
                        ? req.businessDayConvention()
                        : BusinessDayConvention.UNADJUSTED,
                Boolean.TRUE.equals(req.endOfMonth()),
                req.currency() != null ? req.currency() : "USD"
        );
    }

    public static MarketDataSnapshot toMarketData(PriceBondRequest req) {
        return new MarketDataSnapshot(
                req.settlementDate(),
                req.marketYield(),
                req.compoundingFrequency(),
                req.compoundingConvention() != null
                        ? req.compoundingConvention()
                        : CompoundingConvention.PERIODIC
        );
    }

    public static MarketDataSnapshot toMarketData(RiskAnalyticsRequest req) {
        return new MarketDataSnapshot(
                req.settlementDate(),
                req.marketYield(),
                req.compoundingFrequency(),
                req.compoundingConvention() != null
                        ? req.compoundingConvention()
                        : CompoundingConvention.PERIODIC
        );
    }

    public static ScheduleDirection toScheduleDirection(ScheduleOptionsRequest options) {
        return options != null && options.direction() != null
                ? options.direction()
                : ScheduleDirection.BACKWARD;
    }

    public static HolidayCalendar toHolidayCalendar(ScheduleOptionsRequest options) {
        if (options == null || options.holidays() == null || options.holidays().isEmpty()) {
            return HolidayCalendar.weekendOnly();
        }
        return HolidayCalendar.of(options.holidays());
    }

    public static BondPriceResponse toPriceResponse(BondPricingResult r) {
        List<CashFlowPresentValueResponse> flows = r.cashFlowPresentValues().stream()
                .map(BondApiMapper::toCashFlowResponse)
                .toList();
        return new BondPriceResponse(
                r.isin(),
                r.currency(),
                r.settlementDate(),
                r.marketYield(),
                r.compoundingConvention(),
                r.effectiveCompoundingFrequency(),
                r.dirtyPrice(),
                r.accruedInterest(),
                r.cleanPrice(),
                r.dirtyPricePer100(),
                r.accruedInterestPer100(),
                r.cleanPricePer100(),
                flows
        );
    }

    public static RiskAnalyticsResponse toRiskResponse(BondPricingResult pricing, BondRiskMetrics metrics) {
        return new RiskAnalyticsResponse(
                pricing.isin(),
                pricing.currency(),
                pricing.settlementDate(),
                pricing.marketYield(),
                pricing.compoundingConvention(),
                pricing.effectiveCompoundingFrequency(),
                pricing.dirtyPrice(),
                pricing.cleanPrice(),
                pricing.accruedInterest(),
                metrics.macaulayDuration(),
                metrics.modifiedDuration(),
                metrics.convexity(),
                metrics.dv01(),
                metrics.dv01Per100()
        );
    }

    private static CashFlowPresentValueResponse toCashFlowResponse(CashFlowPresentValue pv) {
        CashFlow cf = pv.cashFlow();
        return new CashFlowPresentValueResponse(
                cf.periodIndex(),
                cf.accrualStartDate(),
                cf.accrualEndDate(),
                cf.paymentDate(),
                cf.couponAmount(),
                cf.principalAmount(),
                cf.totalAmount(),
                cf.yearFraction(),
                cf.stub(),
                pv.yearFractionFromSettle(),
                pv.discountFactor(),
                pv.presentValue()
        );
    }
}
