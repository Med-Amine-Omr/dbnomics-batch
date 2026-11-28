package com.amineomrani.dbnomics.application.port.in;

/**
 * Raised when the restart of an execution that neither failed nor stopped is requested.
 */
public class IngestionNotRestartableException extends RuntimeException {

    public IngestionNotRestartableException(String message) {
        super(message);
    }
}
