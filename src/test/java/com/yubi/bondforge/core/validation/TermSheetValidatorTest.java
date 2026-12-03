package com.yubi.bondforge.core.validation;

import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TermSheetValidatorTest {

    @Test
    void acceptsValidBondAndMarketData() {
        Bond bond = baseBuilder().build();
        MarketDataSnapshot market = new MarketDataSnapshot(
                LocalDate.of(2025, 6, 1), new BigDecimal("0.055"), 2);

        assertDoesNotThrow(() -> TermSheetValidator.validateForPricing(bond, market));
    }

    @Test
    void supportsNegativeZeroAndPositiveCouponRatesForCouponBearingBonds() {
        Bond negativeCoupon = baseBuilder().couponRate(new BigDecimal("-0.0025")).build();
        Bond zeroCouponBearing = baseBuilder().couponRate(BigDecimal.ZERO).build();
        Bond highCoupon = baseBuilder().couponRate(new BigDecimal("1.25")).build();

        assertDoesNotThrow(() -> TermSheetValidator.validateBond(negativeCoupon));
        assertDoesNotThrow(() -> TermSheetValidator.validateBond(zeroCouponBearing));
        assertDoesNotThrow(() -> TermSheetValidator.validateBond(highCoupon));
    }

    @Test
    void rejectsZeroCouponBondWithNonZeroCouponRate() {
        Bond positiveRate = baseBuilder()
                .couponFrequency(CouponFrequency.ZERO_COUPON)
                .couponRate(new BigDecimal("0.04"))
                .build();
        Bond negativeRate = baseBuilder()
                .couponFrequency(CouponFrequency.ZERO_COUPON)
                .couponRate(new BigDecimal("-0.01"))
                .build();

        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateBond(positiveRate));
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateBond(negativeRate));
    }

    @Test
    void validatesIsinFormatAndLuhnChecksum() {
        assertDoesNotThrow(() -> TermSheetValidator.validateIsin("US0378331005"));
        assertDoesNotThrow(() -> TermSheetValidator.validateIsin("US912828ZT04"));
        assertDoesNotThrow(() -> TermSheetValidator.validateIsin("GB0002634946"));
        assertDoesNotThrow(() -> TermSheetValidator.validateIsin("DE0001102580"));

        // Corrupted check digit
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateIsin("US0378331006"));
        // Lowercase
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateIsin("us0378331005"));
        // Invalid length
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateIsin("US037833100"));
        // Non-numeric check digit
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateIsin("US037833100A"));
        // Invalid country prefix
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateIsin("1S0378331005"));
    }

    @Test
    void validatesIso4217CurrencyCodes() {
        assertDoesNotThrow(() -> TermSheetValidator.validateCurrency("USD"));
        assertDoesNotThrow(() -> TermSheetValidator.validateCurrency("INR"));
        assertDoesNotThrow(() -> TermSheetValidator.validateCurrency("EUR"));
        assertDoesNotThrow(() -> TermSheetValidator.validateCurrency("JPY"));

        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateCurrency("ZZZ"));
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateCurrency("usd"));
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateCurrency("US"));
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateCurrency("US1"));
    }

    @Test
    void validatesDiscountFactorOnlyWhenCompoundingFrequencyIsExplicit() {
        Bond bond = baseBuilder().build();
        LocalDate settlement = LocalDate.of(2025, 6, 1);

        // Explicit compoundingFrequency=2 with yield=-2.0 => 1 + (-2.0)/2 = 0 (invalid)
        MarketDataSnapshot invalidFactor = new MarketDataSnapshot(settlement, new BigDecimal("-2.0"), 2);
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateForPricing(bond, invalidFactor));

        // Explicit non-positive compoundingFrequency
        MarketDataSnapshot invalidFreq = new MarketDataSnapshot(settlement, new BigDecimal("0.05"), 0);
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateForPricing(bond, invalidFreq));

        // Null compoundingFrequency: no default assumed, so validation does not reject based on assumed frequency
        MarketDataSnapshot noExplicitFreq = new MarketDataSnapshot(settlement, new BigDecimal("-2.0"), null);
        assertDoesNotThrow(() -> TermSheetValidator.validateForPricing(bond, noExplicitFreq));

        // CONTINUOUS compounding accepts any finite real yield regardless of optional compoundingFrequency
        MarketDataSnapshot continuousExtreme = new MarketDataSnapshot(
                settlement, new BigDecimal("-2.5"), 2, CompoundingConvention.CONTINUOUS);
        assertDoesNotThrow(() -> TermSheetValidator.validateForPricing(bond, continuousExtreme));
    }

    @Test
    void rejectsInvalidFaceValueAndDateInvariants() {
        assertThrows(BondValidationException.class, () ->
                TermSheetValidator.validateBond(baseBuilder().faceValue(BigDecimal.ZERO).build()));

        assertThrows(BondValidationException.class, () ->
                TermSheetValidator.validateBond(baseBuilder()
                        .issueDate(LocalDate.of(2030, 1, 15))
                        .maturityDate(LocalDate.of(2030, 1, 15))
                        .build()));

        Bond bond = baseBuilder().build();
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateForPricing(
                bond, new MarketDataSnapshot(LocalDate.of(2025, 1, 14), new BigDecimal("0.05"), 2)));
        assertThrows(BondValidationException.class, () -> TermSheetValidator.validateForPricing(
                bond, new MarketDataSnapshot(LocalDate.of(2030, 1, 15), new BigDecimal("0.05"), 2)));

        assertThrows(BondValidationException.class, () ->
                TermSheetValidator.validateBond(baseBuilder()
                        .firstCouponDate(LocalDate.of(2026, 1, 15))
                        .penultimateCouponDate(LocalDate.of(2025, 7, 15))
                        .build()));
    }

    private static Bond.Builder baseBuilder() {
        return Bond.builder()
                .isin("US912828ZT04")
                .faceValue(new BigDecimal("1000"))
                .couponRate(new BigDecimal("0.05"))
                .issueDate(LocalDate.of(2025, 1, 15))
                .maturityDate(LocalDate.of(2030, 1, 15))
                .couponFrequency(CouponFrequency.SEMI_ANNUAL)
                .dayCountConvention(DayCountConvention.ACT_ACT_ICMA)
                .currency("USD");
    }
}
