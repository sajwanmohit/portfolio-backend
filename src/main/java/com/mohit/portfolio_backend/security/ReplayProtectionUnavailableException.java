package com.mohit.portfolio_backend.security;

public class ReplayProtectionUnavailableException extends RuntimeException {
    public ReplayProtectionUnavailableException(Throwable cause) {
        super(cause);
    }
}
