package com.yubi.bondforge.core.validation;

import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.Currency;
import java.util.regex.Pattern;

/**
 * Validates bond term-sheet invariants, ISO 6166 ISIN format/checksum, ISO 4217 currency codes,
 * and market data inputs.
 *
 * <h3>Supported Coupon-Rate Rules</h3>
 * <ul>
 *   <li>Coupon-bearing bonds ({@link CouponFrequency#ANNUAL}, {@link CouponFrequency#SEMI_ANNUAL},
 *       {@link CouponFrequency#QUARTERLY}, {@link CouponFrequency#MONTHLY}) support positive, zero,
 *       and negative annualized coupon rates (e.g., negative-rate sovereigns or inverse notes).</li>
 *   <li>{@link CouponFrequency#ZERO_COUPON} bonds must have an exact {@code couponRate} of {@code 0}.</li>
 * </ul>
 *
 * <h3>Discount Factor Validation</h3>
 * <p>When {@link MarketDataSnapshot#compoundingFrequency()} is explicitly provided, it must be
 * strictly positive and the per-period compounding factor {@code 1 + marketYield / compoundingFrequency}
 * must be strictly positive. No default compounding frequency is assumed during validation.</p>
 */
public final class TermSheetValidator {

    private static final Pattern ISIN_PATTERN = Pattern.compile("^[A-Z]{2}[A-Z0-9]{9}[0-9]$");
    private static final Pattern CURRENCY_PATTERN = Pattern.compile("^[A-Z]{3}$");

    private TermSheetValidator() {
    }

    public static void validateBond(Bond bond) {
        if (bond == null) {
            throw new BondValidationException("Bond must not be null");
        }
        validateIsin(bond.isin());
        validateCurrency(bond.currency());

        if (bond.faceValue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BondValidationException(
                    "faceValue must be strictly positive, got: " + bond.faceValue());
        }

        validateCouponRate(bond.couponRate(), bond.couponFrequency());
        validateDates(bond);
    }

    public static void validateForPricing(Bond bond, MarketDataSnapshot marketData) {
        validateBond(bond);
        if (marketData == null) {
            throw new BondValidationException("marketData must not be null");
        }

        LocalDate settlement = marketData.settlementDate();
        if (settlement.isBefore(bond.issueDate())) {
            throw new BondValidationException(
                    "settlementDate (" + settlement + ") cannot precede issueDate (" + bond.issueDate() + ")");
        }
        if (!settlement.isBefore(bond.maturityDate())) {
            throw new BondValidationException(
                    "settlementDate (" + settlement + ") must be strictly before maturityDate (" + bond.maturityDate() + ")");
        }

        CompoundingConvention convention = marketData.compoundingConvention();
        if (convention == CompoundingConvention.CONTINUOUS) {
            return;
        }
        if (convention == CompoundingConvention.ANNUAL) {
            BigDecimal annualFactor = BigDecimal.ONE.add(marketData.marketYield(), MathContext.DECIMAL128);
            if (annualFactor.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BondValidationException(
                        "marketYield (" + marketData.marketYield()
                                + ") with ANNUAL compounding yields non-positive discount factor: " + annualFactor);
            }
            return;
        }

        Integer compFreq = marketData.compoundingFrequency();
        if (compFreq != null) {
            if (compFreq <= 0) {
                throw new BondValidationException(
                        "compoundingFrequency must be strictly positive when provided, got: " + compFreq);
            }
            BigDecimal periodicFactor = BigDecimal.ONE.add(
                    marketData.marketYield().divide(BigDecimal.valueOf(compFreq), MathContext.DECIMAL128),
                    MathContext.DECIMAL128);
            if (periodicFactor.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BondValidationException(
                        "marketYield (" + marketData.marketYield() + ") with compoundingFrequency ("
                                + compFreq + ") yields non-positive discount factor: " + periodicFactor);
            }
        }
    }

    /**
     * Validates ISO 6166 ISIN structure (2-letter country prefix, 9-char NSIN, 1 check digit)
     * and Luhn mod-10 checksum.
     */
    public static void validateIsin(String isin) {
        if (isin == null || !ISIN_PATTERN.matcher(isin).matches()) {
            throw new BondValidationException(
                    "Invalid ISIN format (expected 12 chars [A-Z]{2}[A-Z0-9]{9}[0-9]): " + isin);
        }
        if (!hasValidIsinChecksum(isin)) {
            throw new BondValidationException("Invalid ISIN check digit: " + isin);
        }
    }

    /**
     * Validates that {@code currency} is a valid uppercase 3-letter ISO 4217 currency code.
     */
    public static void validateCurrency(String currency) {
        if (currency == null || !CURRENCY_PATTERN.matcher(currency).matches()) {
            throw new BondValidationException(
                    "Invalid currency format (expected 3 uppercase ISO 4217 letters): " + currency);
        }
        try {
            Currency.getInstance(currency);
        } catch (IllegalArgumentException ex) {
            throw new BondValidationException("Unknown ISO 4217 currency code: " + currency);
        }
    }

    private static void validateCouponRate(BigDecimal couponRate, CouponFrequency frequency) {
        if (frequency == CouponFrequency.ZERO_COUPON && couponRate.compareTo(BigDecimal.ZERO) != 0) {
            throw new BondValidationException(
                    "ZERO_COUPON bond must have couponRate == 0, got: " + couponRate);
        }
    }

    private static void validateDates(Bond bond) {
        if (!bond.issueDate().isBefore(bond.maturityDate())) {
            throw new BondValidationException(
                    "issueDate (" + bond.issueDate() + ") must be strictly before maturityDate (" + bond.maturityDate() + ")");
        }
        if (bond.firstCouponDate() != null) {
            if (!bond.firstCouponDate().isAfter(bond.issueDate())
                    || bond.firstCouponDate().isAfter(bond.maturityDate())) {
                throw new BondValidationException(
                        "firstCouponDate must be in (issueDate, maturityDate]");
            }
        }
        if (bond.penultimateCouponDate() != null) {
            if (!bond.penultimateCouponDate().isAfter(bond.issueDate())
                    || !bond.penultimateCouponDate().isBefore(bond.maturityDate())) {
                throw new BondValidationException(
                        "penultimateCouponDate must be in (issueDate, maturityDate)");
            }
            if (bond.firstCouponDate() != null
                    && bond.penultimateCouponDate().isBefore(bond.firstCouponDate())) {
                throw new BondValidationException(
                        "penultimateCouponDate must not precede firstCouponDate");
            }
        }
    }

    private static boolean hasValidIsinChecksum(String isin) {
        StringBuilder digits = new StringBuilder(24);
        for (int i = 0; i < isin.length(); i++) {
            char ch = isin.charAt(i);
            if (ch >= '0' && ch <= '9') {
                digits.append(ch);
            } else {
                digits.append(ch - 'A' + 10);
            }
        }

        int sum = 0;
        boolean doubleDigit = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleDigit) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }
}
