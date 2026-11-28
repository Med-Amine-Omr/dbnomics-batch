package com.amineomrani.dbnomics.application.port.in;

/**
 * Raised when a requested ingestion execution does not exist.
 */
public class IngestionNotFoundException extends RuntimeException {

    public IngestionNotFoundException(String message) {
        super(message);
    }
}
