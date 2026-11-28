package com.amineomrani.dbnomics.application.port.in;

/**
 * Raised when an ingestion request is invalid.
 */
public class InvalidIngestionCommandException extends RuntimeException {

    public InvalidIngestionCommandException(String message) {
        super(message);
    }
}
