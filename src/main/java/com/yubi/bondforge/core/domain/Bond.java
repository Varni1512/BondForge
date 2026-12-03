package com.yubi.bondforge.core.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Immutable fixed-rate bond term-sheet specification.
 *
 * @param isin                  ISO 6166 12-character International Securities Identification Number
 * @param faceValue             Par / redemption principal amount (must be strictly positive)
 * @param couponRate            Annualized coupon rate as a decimal (e.g., 0.05 for 5.00%;
 *                              negative, zero, and positive rates are supported for coupon-bearing bonds;
 *                              must be zero for {@link CouponFrequency#ZERO_COUPON})
 * @param issueDate             Dated date / accrual start date
 * @param maturityDate          Final principal redemption date
 * @param firstCouponDate       Optional explicit first coupon date for short/long first stub periods
 * @param penultimateCouponDate Optional explicit penultimate coupon date for short/long final stub periods
 * @param couponFrequency       Number of coupon payments per year
 * @param dayCountConvention    Day-count convention for accrual and discounting
 * @param businessDayConvention Business day adjustment rule for payment dates
 * @param endOfMonth            If true, regular coupon dates snap to the last day of their month
 * @param currency              ISO 4217 3-letter currency code (e.g., "USD", "INR", "EUR")
 */
public record Bond(
        String isin,
        BigDecimal faceValue,
        BigDecimal couponRate,
        LocalDate issueDate,
        LocalDate maturityDate,
        LocalDate firstCouponDate,
        LocalDate penultimateCouponDate,
        CouponFrequency couponFrequency,
        DayCountConvention dayCountConvention,
        BusinessDayConvention businessDayConvention,
        boolean endOfMonth,
        String currency
) {
    public Bond {
        Objects.requireNonNull(isin, "isin must not be null");
        Objects.requireNonNull(faceValue, "faceValue must not be null");
        Objects.requireNonNull(couponRate, "couponRate must not be null");
        Objects.requireNonNull(issueDate, "issueDate must not be null");
        Objects.requireNonNull(maturityDate, "maturityDate must not be null");
        Objects.requireNonNull(couponFrequency, "couponFrequency must not be null");
        Objects.requireNonNull(dayCountConvention, "dayCountConvention must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        businessDayConvention = businessDayConvention != null
                ? businessDayConvention
                : BusinessDayConvention.UNADJUSTED;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private String isin;
        private BigDecimal faceValue = BigDecimal.valueOf(100);
        private BigDecimal couponRate = BigDecimal.ZERO;
        private LocalDate issueDate;
        private LocalDate maturityDate;
        private LocalDate firstCouponDate;
        private LocalDate penultimateCouponDate;
        private CouponFrequency couponFrequency = CouponFrequency.SEMI_ANNUAL;
        private DayCountConvention dayCountConvention = DayCountConvention.ACT_ACT_ICMA;
        private BusinessDayConvention businessDayConvention = BusinessDayConvention.UNADJUSTED;
        private boolean endOfMonth = false;
        private String currency = "USD";

        public Builder isin(String isin) {
            this.isin = isin;
            return this;
        }

        public Builder faceValue(BigDecimal faceValue) {
            this.faceValue = faceValue;
            return this;
        }

        public Builder couponRate(BigDecimal couponRate) {
            this.couponRate = couponRate;
            return this;
        }

        public Builder issueDate(LocalDate issueDate) {
            this.issueDate = issueDate;
            return this;
        }

        public Builder maturityDate(LocalDate maturityDate) {
            this.maturityDate = maturityDate;
            return this;
        }

        public Builder firstCouponDate(LocalDate firstCouponDate) {
            this.firstCouponDate = firstCouponDate;
            return this;
        }

        public Builder penultimateCouponDate(LocalDate penultimateCouponDate) {
            this.penultimateCouponDate = penultimateCouponDate;
            return this;
        }

        public Builder couponFrequency(CouponFrequency couponFrequency) {
            this.couponFrequency = couponFrequency;
            return this;
        }

        public Builder dayCountConvention(DayCountConvention dayCountConvention) {
            this.dayCountConvention = dayCountConvention;
            return this;
        }

        public Builder businessDayConvention(BusinessDayConvention businessDayConvention) {
            this.businessDayConvention = businessDayConvention;
            return this;
        }

        public Builder endOfMonth(boolean endOfMonth) {
            this.endOfMonth = endOfMonth;
            return this;
        }

        public Builder currency(String currency) {
            this.currency = currency;
            return this;
        }

        public Bond build() {
            return new Bond(
                    isin,
                    faceValue,
                    couponRate,
                    issueDate,
                    maturityDate,
                    firstCouponDate,
                    penultimateCouponDate,
                    couponFrequency,
                    dayCountConvention,
                    businessDayConvention,
                    endOfMonth,
                    currency
            );
        }
    }
}
