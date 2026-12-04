package com.yubi.bondforge.core.validation;

/**
 * Thrown when a bond term sheet, identifier, currency, or market input violates domain invariants.
 */
public class BondValidationException extends IllegalArgumentException {

    public BondValidationException(String message) {
        super(message);
    }
}
