package com.amineomrani.dbnomics.application.model;

import java.util.Objects;

/**
 * Comparison of a sequential and a chunk ingestion.
 *
 * @param sequential      the sequential execution
 * @param chunk           the chunk execution
 * @param sameInput       whether both executions read and stored the same number of observations,
 *                        which is required for the comparison to be meaningful
 * @param speedUp         sequential duration divided by chunk duration
 * @param commitReduction sequential commits divided by chunk commits
 */
public record IngestionComparison(IngestionReport sequential,
                                  IngestionReport chunk,
                                  boolean sameInput,
                                  double speedUp,
                                  double commitReduction) {

    public IngestionComparison {
        Objects.requireNonNull(sequential, "sequential must not be null");
        Objects.requireNonNull(chunk, "chunk must not be null");
    }

    /**
     * Compares two completed executions.
     *
     * @throws IllegalArgumentException if an execution has the wrong mode or is not finished
     */
    public static IngestionComparison of(IngestionReport sequential, IngestionReport chunk) {
        if (sequential.mode() != ProcessingMode.SEQUENTIAL || chunk.mode() != ProcessingMode.CHUNK) {
            throw new IllegalArgumentException("expected a sequential and a chunk execution");
        }
        long sequentialMillis = durationMillis(sequential);
        long chunkMillis = durationMillis(chunk);
        boolean sameInput = sequential.readCount() == chunk.readCount()
                && sequential.writeCount() == chunk.writeCount();
        return new IngestionComparison(
                sequential,
                chunk,
                sameInput,
                ratio(sequentialMillis, chunkMillis),
                ratio(sequential.commitCount(), chunk.commitCount()));
    }

    /** Durations below one millisecond count as one millisecond, to avoid dividing by zero. */
    private static long durationMillis(IngestionReport report) {
        return report.duration()
                .map(duration -> Math.max(1, duration.toMillis()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "execution " + report.executionId() + " is not finished"));
    }

    private static double ratio(long numerator, long denominator) {
        return Math.round(100.0 * numerator / Math.max(1, denominator)) / 100.0;
    }
}
