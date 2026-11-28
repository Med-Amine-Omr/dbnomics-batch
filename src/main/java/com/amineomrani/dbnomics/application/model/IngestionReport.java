package com.amineomrani.dbnomics.application.model;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * State and metrics of one ingestion execution.
 *
 * @param executionId identifier of the execution
 * @param mode        processing mode
 * @param chunkSize   chunk size in chunk mode, {@code null} in sequential mode
 * @param status      lifecycle status
 * @param startTime   start of the execution, {@code null} if not started yet
 * @param endTime     end of the execution, {@code null} while running
 * @param readCount   raw observations read
 * @param writeCount  observations stored
 * @param filterCount raw observations rejected by the business rules
 * @param commitCount transactions committed
 * @param failures    messages of the errors that made the execution fail
 */
public record IngestionReport(long executionId,
                              ProcessingMode mode,
                              Integer chunkSize,
                              IngestionStatus status,
                              Instant startTime,
                              Instant endTime,
                              long readCount,
                              long writeCount,
                              long filterCount,
                              long commitCount,
                              List<String> failures) {

    public IngestionReport {
        Objects.requireNonNull(mode, "mode must not be null");
        Objects.requireNonNull(status, "status must not be null");
        failures = failures == null ? List.of() : List.copyOf(failures);
    }

    /** Duration of a finished execution. */
    public Optional<Duration> duration() {
        if (startTime == null || endTime == null) {
            return Optional.empty();
        }
        return Optional.of(Duration.between(startTime, endTime));
    }
}
