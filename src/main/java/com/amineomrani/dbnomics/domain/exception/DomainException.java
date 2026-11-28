package com.amineomrani.dbnomics.domain.exception;

/**
 * Base class of all business rule violations raised by the domain.
 */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }

    protected DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
