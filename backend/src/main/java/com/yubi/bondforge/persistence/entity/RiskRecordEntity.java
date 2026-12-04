package com.yubi.bondforge.persistence.entity;

import com.yubi.bondforge.core.domain.CompoundingConvention;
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
@Table(name = "risk_records")
public class RiskRecordEntity {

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

    @Column(name = "dirty_price", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal dirtyPrice;

    @Column(name = "clean_price", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal cleanPrice;

    @Column(name = "accrued_interest", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal accruedInterest;

    @Column(name = "macaulay_duration", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal macaulayDuration;

    @Column(name = "modified_duration", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal modifiedDuration;

    @Column(nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal convexity;

    @Column(nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal dv01;

    @Column(name = "dv01_per_100", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal dv01Per100;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public RiskRecordEntity() {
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
    public BigDecimal getDirtyPrice() { return dirtyPrice; }
    public void setDirtyPrice(BigDecimal dirtyPrice) { this.dirtyPrice = dirtyPrice; }
    public BigDecimal getCleanPrice() { return cleanPrice; }
    public void setCleanPrice(BigDecimal cleanPrice) { this.cleanPrice = cleanPrice; }
    public BigDecimal getAccruedInterest() { return accruedInterest; }
    public void setAccruedInterest(BigDecimal accruedInterest) { this.accruedInterest = accruedInterest; }
    public BigDecimal getMacaulayDuration() { return macaulayDuration; }
    public void setMacaulayDuration(BigDecimal macaulayDuration) { this.macaulayDuration = macaulayDuration; }
    public BigDecimal getModifiedDuration() { return modifiedDuration; }
    public void setModifiedDuration(BigDecimal modifiedDuration) { this.modifiedDuration = modifiedDuration; }
    public BigDecimal getConvexity() { return convexity; }
    public void setConvexity(BigDecimal convexity) { this.convexity = convexity; }
    public BigDecimal getDv01() { return dv01; }
    public void setDv01(BigDecimal dv01) { this.dv01 = dv01; }
    public BigDecimal getDv01Per100() { return dv01Per100; }
    public void setDv01Per100(BigDecimal dv01Per100) { this.dv01Per100 = dv01Per100; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
