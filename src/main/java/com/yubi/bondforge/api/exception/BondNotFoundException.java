package com.yubi.bondforge.api.exception;

public class BondNotFoundException extends RuntimeException {
    public BondNotFoundException(String message) {
        super(message);
    }
}
