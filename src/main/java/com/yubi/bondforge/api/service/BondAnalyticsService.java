package com.yubi.bondforge.api.service;

import com.yubi.bondforge.api.dto.BondPriceResponse;
import com.yubi.bondforge.api.dto.PriceBondRequest;
import com.yubi.bondforge.api.dto.RiskAnalyticsRequest;
import com.yubi.bondforge.api.dto.RiskAnalyticsResponse;
import com.yubi.bondforge.api.dto.YieldCalculationRequest;
import com.yubi.bondforge.api.dto.YieldCalculationRequest.PriceType;
import com.yubi.bondforge.api.dto.YieldCalculationResponse;
import com.yubi.bondforge.api.mapper.BondApiMapper;
import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BondPricingResult;
import com.yubi.bondforge.core.domain.BondRiskMetrics;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import com.yubi.bondforge.core.pricing.BondPricer;
import com.yubi.bondforge.core.pricing.RiskAnalyticsCalculator;
import com.yubi.bondforge.core.pricing.YieldCalculator;
import com.yubi.bondforge.core.schedule.HolidayCalendar;
import com.yubi.bondforge.core.schedule.ScheduleDirection;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Stateless application service orchestrating REST API requests through the pure Java core engine.
 * All financial calculations execute outside database transactions; persistence occurs only when
 * {@code persist == true}.
 */
@Service
public class BondAnalyticsService {

    private final BondPersistenceService persistenceService;

    public BondAnalyticsService(BondPersistenceService persistenceService) {
        this.persistenceService = persistenceService;
    }

    public BondPriceResponse priceBond(PriceBondRequest request) {
        Bond bond = BondApiMapper.toDomain(request.bond());
        MarketDataSnapshot market = BondApiMapper.toMarketData(request);
        ScheduleDirection direction = BondApiMapper.toScheduleDirection(request.scheduleOptions());
        HolidayCalendar calendar = BondApiMapper.toHolidayCalendar(request.scheduleOptions());

        BondPricingResult result = BondPricer.price(bond, market, direction, calendar);
        if (Boolean.TRUE.equals(request.persist())) {
            persistenceService.savePricingRecord(result, direction);
        }
        return BondApiMapper.toPriceResponse(result);
    }

    public YieldCalculationResponse calculateYield(YieldCalculationRequest request) {
        Bond bond = BondApiMapper.toDomain(request.bond());
        ScheduleDirection direction = BondApiMapper.toScheduleDirection(request.scheduleOptions());
        HolidayCalendar calendar = BondApiMapper.toHolidayCalendar(request.scheduleOptions());

        PriceType priceType = request.priceType() != null ? request.priceType() : PriceType.CLEAN;
        CompoundingConvention convention = request.compoundingConvention() != null
                ? request.compoundingConvention()
                : CompoundingConvention.PERIODIC;

        BigDecimal solvedYield = priceType == PriceType.DIRTY
                ? YieldCalculator.yieldFromDirtyPrice(
                        bond, request.settlementDate(), request.targetPrice(),
                        request.compoundingFrequency(), convention, direction, calendar)
                : YieldCalculator.yieldFromCleanPrice(
                        bond, request.settlementDate(), request.targetPrice(),
                        request.compoundingFrequency(), convention, direction, calendar);

        if (Boolean.TRUE.equals(request.persist())) {
            persistenceService.saveYieldRecord(
                    bond.isin(), request.settlementDate(), request.targetPrice(),
                    priceType.name(), convention, request.compoundingFrequency(), solvedYield);
        }

        return new YieldCalculationResponse(
                bond.isin(),
                request.settlementDate(),
                request.targetPrice(),
                priceType,
                convention,
                request.compoundingFrequency(),
                solvedYield
        );
    }

    public RiskAnalyticsResponse calculateRisk(RiskAnalyticsRequest request) {
        Bond bond = BondApiMapper.toDomain(request.bond());
        MarketDataSnapshot market = BondApiMapper.toMarketData(request);
        ScheduleDirection direction = BondApiMapper.toScheduleDirection(request.scheduleOptions());
        HolidayCalendar calendar = BondApiMapper.toHolidayCalendar(request.scheduleOptions());

        BondPricingResult pricing = BondPricer.price(bond, market, direction, calendar);
        BondRiskMetrics metrics = RiskAnalyticsCalculator.calculate(bond, market, direction, calendar);
        if (Boolean.TRUE.equals(request.persist())) {
            persistenceService.saveRiskRecord(pricing, metrics);
        }
        return BondApiMapper.toRiskResponse(pricing, metrics);
    }
}
