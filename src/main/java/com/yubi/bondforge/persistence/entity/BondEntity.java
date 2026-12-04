package com.yubi.bondforge.persistence.entity;

import com.yubi.bondforge.core.domain.BusinessDayConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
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
@Table(name = "bonds")
public class BondEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 12)
    private String isin;

    @Column(name = "face_value", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal faceValue;

    @Column(name = "coupon_rate", nullable = false, columnDefinition = "NUMERIC")
    private BigDecimal couponRate;

    @Column(name = "issue_date", nullable = false)
    private LocalDate issueDate;

    @Column(name = "maturity_date", nullable = false)
    private LocalDate maturityDate;

    @Column(name = "first_coupon_date")
    private LocalDate firstCouponDate;

    @Column(name = "penultimate_coupon_date")
    private LocalDate penultimateCouponDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "coupon_frequency", nullable = false, length = 32)
    private CouponFrequency couponFrequency;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_count_convention", nullable = false, length = 32)
    private DayCountConvention dayCountConvention;

    @Enumerated(EnumType.STRING)
    @Column(name = "business_day_convention", nullable = false, length = 32)
    private BusinessDayConvention businessDayConvention;

    @Column(name = "end_of_month", nullable = false)
    private boolean endOfMonth;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public BondEntity() {
    }

    public Long getId() { return id; }
    public String getIsin() { return isin; }
    public void setIsin(String isin) { this.isin = isin; }
    public BigDecimal getFaceValue() { return faceValue; }
    public void setFaceValue(BigDecimal faceValue) { this.faceValue = faceValue; }
    public BigDecimal getCouponRate() { return couponRate; }
    public void setCouponRate(BigDecimal couponRate) { this.couponRate = couponRate; }
    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
    public LocalDate getMaturityDate() { return maturityDate; }
    public void setMaturityDate(LocalDate maturityDate) { this.maturityDate = maturityDate; }
    public LocalDate getFirstCouponDate() { return firstCouponDate; }
    public void setFirstCouponDate(LocalDate firstCouponDate) { this.firstCouponDate = firstCouponDate; }
    public LocalDate getPenultimateCouponDate() { return penultimateCouponDate; }
    public void setPenultimateCouponDate(LocalDate penultimateCouponDate) { this.penultimateCouponDate = penultimateCouponDate; }
    public CouponFrequency getCouponFrequency() { return couponFrequency; }
    public void setCouponFrequency(CouponFrequency couponFrequency) { this.couponFrequency = couponFrequency; }
    public DayCountConvention getDayCountConvention() { return dayCountConvention; }
    public void setDayCountConvention(DayCountConvention dayCountConvention) { this.dayCountConvention = dayCountConvention; }
    public BusinessDayConvention getBusinessDayConvention() { return businessDayConvention; }
    public void setBusinessDayConvention(BusinessDayConvention businessDayConvention) { this.businessDayConvention = businessDayConvention; }
    public boolean isEndOfMonth() { return endOfMonth; }
    public void setEndOfMonth(boolean endOfMonth) { this.endOfMonth = endOfMonth; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
