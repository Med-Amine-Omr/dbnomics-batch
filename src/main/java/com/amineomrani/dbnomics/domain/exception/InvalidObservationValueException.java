package com.amineomrani.dbnomics.domain.exception;

/**
 * Raised when an observation value published by a provider is not a number.
 */
public class InvalidObservationValueException extends DomainException {

    public InvalidObservationValueException(String rawAmount, Throwable cause) {
        super("Invalid observation value '%s'".formatted(rawAmount), cause);
    }
}
