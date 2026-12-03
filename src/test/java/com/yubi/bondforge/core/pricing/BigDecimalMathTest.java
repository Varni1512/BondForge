package com.yubi.bondforge.core.pricing;

import com.yubi.bondforge.core.validation.BondValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BigDecimalMathTest {

    private static final BigDecimal TOLERANCE = new BigDecimal("1E-31");

    @Test
    void computesExactIntegerAndFractionalPowersAtDecimal128() {
        assertEquals(BigDecimal.ONE, BigDecimalMath.pow(new BigDecimal("1.05"), BigDecimal.ZERO));
        assertEquals(BigDecimal.ONE, BigDecimalMath.pow(BigDecimal.ONE, new BigDecimal("3.75")));
        assertClose(new BigDecimal("1.1025"), BigDecimalMath.pow(new BigDecimal("1.05"), BigDecimal.valueOf(2)));
        assertClose(new BigDecimal("888.4870479156889051805822826033676"),
                BigDecimal.valueOf(1000).multiply(
                        BigDecimalMath.pow(new BigDecimal("1.03"), BigDecimal.valueOf(-4)), BigDecimalMath.MC));

        // 4^(0.5) = 2
        assertClose(BigDecimal.valueOf(2), BigDecimalMath.pow(BigDecimal.valueOf(4), new BigDecimal("0.5")));
    }

    @Test
    void computesLnAndExpInversesAtDecimal128() {
        BigDecimal x = new BigDecimal("1.025");
        BigDecimal lnX = BigDecimalMath.ln(x);
        BigDecimal roundTrip = BigDecimalMath.exp(lnX);
        assertClose(x, roundTrip);

        assertEquals(BigDecimal.ZERO, BigDecimalMath.ln(BigDecimal.ONE));
        assertEquals(BigDecimal.ONE, BigDecimalMath.exp(BigDecimal.ZERO));
    }

    @Test
    void rejectsInvalidDomainsAndExtremeExponents() {
        assertThrows(BondValidationException.class, () -> BigDecimalMath.ln(BigDecimal.ZERO));
        assertThrows(BondValidationException.class, () -> BigDecimalMath.ln(new BigDecimal("-1")));
        assertThrows(BondValidationException.class, () -> BigDecimalMath.pow(BigDecimal.ZERO, BigDecimal.ONE));
        assertThrows(BondValidationException.class, () -> BigDecimalMath.exp(new BigDecimal("10001")));
    }

    private static void assertClose(BigDecimal expected, BigDecimal actual) {
        BigDecimal diff = expected.subtract(actual).abs();
        if (diff.compareTo(TOLERANCE) > 0) {
            throw new AssertionError("Expected " + expected + " but got " + actual + " (diff=" + diff + ")");
        }
    }
}
