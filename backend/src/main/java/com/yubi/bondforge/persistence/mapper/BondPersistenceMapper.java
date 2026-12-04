package com.yubi.bondforge.persistence.mapper;

import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BondPricingResult;
import com.yubi.bondforge.core.domain.BondRiskMetrics;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.schedule.ScheduleDirection;
import com.yubi.bondforge.persistence.entity.BondEntity;
import com.yubi.bondforge.persistence.entity.PricingRecordEntity;
import com.yubi.bondforge.persistence.entity.RiskRecordEntity;
import com.yubi.bondforge.persistence.entity.YieldRecordEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Maps between pure Java core domain models and JPA persistence entities,
 * preserving exact {@link BigDecimal} precision.
 */
public final class BondPersistenceMapper {

    private BondPersistenceMapper() {
    }

    public static BondEntity toEntity(Bond bond) {
        BondEntity entity = new BondEntity();
        entity.setIsin(bond.isin());
        entity.setFaceValue(bond.faceValue());
        entity.setCouponRate(bond.couponRate());
        entity.setIssueDate(bond.issueDate());
        entity.setMaturityDate(bond.maturityDate());
        entity.setFirstCouponDate(bond.firstCouponDate());
        entity.setPenultimateCouponDate(bond.penultimateCouponDate());
        entity.setCouponFrequency(bond.couponFrequency());
        entity.setDayCountConvention(bond.dayCountConvention());
        entity.setBusinessDayConvention(bond.businessDayConvention());
        entity.setEndOfMonth(bond.endOfMonth());
        entity.setCurrency(bond.currency());
        return entity;
    }

    public static Bond toDomain(BondEntity entity) {
        return new Bond(
                entity.getIsin(),
                entity.getFaceValue(),
                entity.getCouponRate(),
                entity.getIssueDate(),
                entity.getMaturityDate(),
                entity.getFirstCouponDate(),
                entity.getPenultimateCouponDate(),
                entity.getCouponFrequency(),
                entity.getDayCountConvention(),
                entity.getBusinessDayConvention(),
                entity.isEndOfMonth(),
                entity.getCurrency()
        );
    }

    public static PricingRecordEntity toPricingEntity(
            BondPricingResult result,
            ScheduleDirection direction,
            Long bondId
    ) {
        PricingRecordEntity entity = new PricingRecordEntity();
        entity.setBondId(bondId);
        entity.setIsin(result.isin());
        entity.setCurrency(result.currency());
        entity.setSettlementDate(result.settlementDate());
        entity.setMarketYield(result.marketYield());
        entity.setCompoundingConvention(result.compoundingConvention());
        entity.setEffectiveCompoundingFrequency(result.effectiveCompoundingFrequency());
        entity.setScheduleDirection(direction);
        entity.setDirtyPrice(result.dirtyPrice());
        entity.setAccruedInterest(result.accruedInterest());
        entity.setCleanPrice(result.cleanPrice());
        entity.setDirtyPricePer100(result.dirtyPricePer100());
        entity.setAccruedInterestPer100(result.accruedInterestPer100());
        entity.setCleanPricePer100(result.cleanPricePer100());
        entity.setCashFlowCount(result.cashFlowPresentValues().size());
        return entity;
    }

    public static YieldRecordEntity toYieldEntity(
            String isin,
            LocalDate settlementDate,
            BigDecimal targetPrice,
            String priceType,
            CompoundingConvention convention,
            Integer compoundingFrequency,
            BigDecimal yieldToMaturity,
            Long bondId
    ) {
        YieldRecordEntity entity = new YieldRecordEntity();
        entity.setBondId(bondId);
        entity.setIsin(isin);
        entity.setSettlementDate(settlementDate);
        entity.setTargetPrice(targetPrice);
        entity.setPriceType(priceType);
        entity.setCompoundingConvention(convention);
        entity.setCompoundingFrequency(compoundingFrequency);
        entity.setYieldToMaturity(yieldToMaturity);
        return entity;
    }

    public static RiskRecordEntity toRiskEntity(
            BondPricingResult pricing,
            BondRiskMetrics metrics,
            Long bondId
    ) {
        RiskRecordEntity entity = new RiskRecordEntity();
        entity.setBondId(bondId);
        entity.setIsin(pricing.isin());
        entity.setCurrency(pricing.currency());
        entity.setSettlementDate(pricing.settlementDate());
        entity.setMarketYield(pricing.marketYield());
        entity.setCompoundingConvention(pricing.compoundingConvention());
        entity.setEffectiveCompoundingFrequency(pricing.effectiveCompoundingFrequency());
        entity.setDirtyPrice(pricing.dirtyPrice());
        entity.setCleanPrice(pricing.cleanPrice());
        entity.setAccruedInterest(pricing.accruedInterest());
        entity.setMacaulayDuration(metrics.macaulayDuration());
        entity.setModifiedDuration(metrics.modifiedDuration());
        entity.setConvexity(metrics.convexity());
        entity.setDv01(metrics.dv01());
        entity.setDv01Per100(metrics.dv01Per100());
        return entity;
    }
}
