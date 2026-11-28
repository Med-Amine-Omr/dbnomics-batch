package com.amineomrani.dbnomics.application.port.out;

/**
 * Raised by an {@link ObservationSource} when the observations cannot be fetched:
 * the source is unreachable, too slow, or answers with an error.
 *
 * <p>Such failures are usually transient, so callers may retry the request.
 */
public class ObservationSourceException extends RuntimeException {

    public ObservationSourceException(String message) {
        super(message);
    }

    public ObservationSourceException(String message, Throwable cause) {
        super(message, cause);
    }
}
