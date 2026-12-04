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
@Table(name = "yield_records")
public class YieldRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bond_id")
    private Long bondId;

    @Column(nullable = false, length = 12)
    private String isin;

    @Column(name = "settlement_date", nullable = false)
    private LocalDate settlementDate;

    @Column(name = "target_price", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal targetPrice;

    @Column(name = "price_type", nullable = false, length = 16)
    private String priceType;

    @Enumerated(EnumType.STRING)
    @Column(name = "compounding_convention", nullable = false, length = 32)
    private CompoundingConvention compoundingConvention;

    @Column(name = "compounding_frequency")
    private Integer compoundingFrequency;

    @Column(name = "yield_to_maturity", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal yieldToMaturity;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public YieldRecordEntity() {
    }

    public Long getId() { return id; }
    public Long getBondId() { return bondId; }
    public void setBondId(Long bondId) { this.bondId = bondId; }
    public String getIsin() { return isin; }
    public void setIsin(String isin) { this.isin = isin; }
    public LocalDate getSettlementDate() { return settlementDate; }
    public void setSettlementDate(LocalDate settlementDate) { this.settlementDate = settlementDate; }
    public BigDecimal getTargetPrice() { return targetPrice; }
    public void setTargetPrice(BigDecimal targetPrice) { this.targetPrice = targetPrice; }
    public String getPriceType() { return priceType; }
    public void setPriceType(String priceType) { this.priceType = priceType; }
    public CompoundingConvention getCompoundingConvention() { return compoundingConvention; }
    public void setCompoundingConvention(CompoundingConvention compoundingConvention) { this.compoundingConvention = compoundingConvention; }
    public Integer getCompoundingFrequency() { return compoundingFrequency; }
    public void setCompoundingFrequency(Integer compoundingFrequency) { this.compoundingFrequency = compoundingFrequency; }
    public BigDecimal getYieldToMaturity() { return yieldToMaturity; }
    public void setYieldToMaturity(BigDecimal yieldToMaturity) { this.yieldToMaturity = yieldToMaturity; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
