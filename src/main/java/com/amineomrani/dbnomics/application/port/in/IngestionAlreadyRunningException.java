package com.amineomrani.dbnomics.application.port.in;

/**
 * Raised when an ingestion is requested while another one is still running.
 */
public class IngestionAlreadyRunningException extends RuntimeException {

    public IngestionAlreadyRunningException(String message) {
        super(message);
    }
}
