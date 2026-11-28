package com.amineomrani.dbnomics.domain.exception;

import com.amineomrani.dbnomics.domain.model.Frequency;

/**
 * Raised when a period code does not match its frequency, or does not denote a real calendar period.
 */
public class InvalidPeriodException extends DomainException {

    public InvalidPeriodException(String code, Frequency frequency) {
        super(message(code, frequency));
    }

    public InvalidPeriodException(String code, Frequency frequency, Throwable cause) {
        super(message(code, frequency), cause);
    }

    private static String message(String code, Frequency frequency) {
        return "Invalid period '%s' for frequency %s".formatted(code, frequency);
    }
}
