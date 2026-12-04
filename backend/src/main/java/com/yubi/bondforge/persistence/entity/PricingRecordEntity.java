package com.yubi.bondforge.persistence.entity;

import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.schedule.ScheduleDirection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "pricing_records")
public class PricingRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bond_id")
    private Long bondId;

    @Column(nullable = false, length = 12)
    private String isin;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "settlement_date", nullable = false)
    private LocalDate settlementDate;

    @Column(name = "market_yield", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal marketYield;

    @Enumerated(EnumType.STRING)
    @Column(name = "compounding_convention", nullable = false, length = 32)
    private CompoundingConvention compoundingConvention;

    @Column(name = "effective_compounding_frequency")
    private Integer effectiveCompoundingFrequency;

    @Enumerated(EnumType.STRING)
    @Column(name = "schedule_direction", nullable = false, length = 16)
    private ScheduleDirection scheduleDirection;

    @Column(name = "dirty_price", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal dirtyPrice;

    @Column(name = "accrued_interest", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal accruedInterest;

    @Column(name = "clean_price", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal cleanPrice;

    @Column(name = "dirty_price_per_100", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal dirtyPricePer100;

    @Column(name = "accrued_interest_per_100", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal accruedInterestPer100;

    @Column(name = "clean_price_per_100", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal cleanPricePer100;

    @Column(name = "cash_flow_count", nullable = false)
    private int cashFlowCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public PricingRecordEntity() {
    }

    public Long getId() { return id; }
    public Long getBondId() { return bondId; }
    public void setBondId(Long bondId) { this.bondId = bondId; }
    public String getIsin() { return isin; }
    public void setIsin(String isin) { this.isin = isin; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public LocalDate getSettlementDate() { return settlementDate; }
    public void setSettlementDate(LocalDate settlementDate) { this.settlementDate = settlementDate; }
    public BigDecimal getMarketYield() { return marketYield; }
    public void setMarketYield(BigDecimal marketYield) { this.marketYield = marketYield; }
    public CompoundingConvention getCompoundingConvention() { return compoundingConvention; }
    public void setCompoundingConvention(CompoundingConvention compoundingConvention) { this.compoundingConvention = compoundingConvention; }
    public Integer getEffectiveCompoundingFrequency() { return effectiveCompoundingFrequency; }
    public void setEffectiveCompoundingFrequency(Integer effectiveCompoundingFrequency) { this.effectiveCompoundingFrequency = effectiveCompoundingFrequency; }
    public ScheduleDirection getScheduleDirection() { return scheduleDirection; }
    public void setScheduleDirection(ScheduleDirection scheduleDirection) { this.scheduleDirection = scheduleDirection; }
    public BigDecimal getDirtyPrice() { return dirtyPrice; }
    public void setDirtyPrice(BigDecimal dirtyPrice) { this.dirtyPrice = dirtyPrice; }
    public BigDecimal getAccruedInterest() { return accruedInterest; }
    public void setAccruedInterest(BigDecimal accruedInterest) { this.accruedInterest = accruedInterest; }
    public BigDecimal getCleanPrice() { return cleanPrice; }
    public void setCleanPrice(BigDecimal cleanPrice) { this.cleanPrice = cleanPrice; }
    public BigDecimal getDirtyPricePer100() { return dirtyPricePer100; }
    public void setDirtyPricePer100(BigDecimal dirtyPricePer100) { this.dirtyPricePer100 = dirtyPricePer100; }
    public BigDecimal getAccruedInterestPer100() { return accruedInterestPer100; }
    public void setAccruedInterestPer100(BigDecimal accruedInterestPer100) { this.accruedInterestPer100 = accruedInterestPer100; }
    public BigDecimal getCleanPricePer100() { return cleanPricePer100; }
    public void setCleanPricePer100(BigDecimal cleanPricePer100) { this.cleanPricePer100 = cleanPricePer100; }
    public int getCashFlowCount() { return cashFlowCount; }
    public void setCashFlowCount(int cashFlowCount) { this.cashFlowCount = cashFlowCount; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
