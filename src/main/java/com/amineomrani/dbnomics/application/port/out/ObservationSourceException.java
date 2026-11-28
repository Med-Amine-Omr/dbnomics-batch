package com.amineomrani.dbnomics.application.port.out;

/**
 * Raised by an {@link ObservationSource} when the observations cannot be fetched.
 *
 * <p>A <em>retryable</em> failure is transient — the source is unreachable, too slow, overloaded or
 * answers with a server error — and the same request may succeed later. A non-retryable failure,
 * such as an unknown dataset or an unreadable response, will fail again whatever the number of attempts.
 */
public class ObservationSourceException extends RuntimeException {

    private final boolean retryable;

    public ObservationSourceException(String message, boolean retryable) {
        super(message);
        this.retryable = retryable;
    }

    public ObservationSourceException(String message, boolean retryable, Throwable cause) {
        super(message, cause);
        this.retryable = retryable;
    }

    /** Whether the same request may succeed if attempted again. */
    public boolean isRetryable() {
        return retryable;
    }
}
