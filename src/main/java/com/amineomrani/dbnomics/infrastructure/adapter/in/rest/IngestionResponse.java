package com.amineomrani.dbnomics.infrastructure.adapter.in.rest;

import com.amineomrani.dbnomics.application.model.IngestionReport;
import com.amineomrani.dbnomics.application.model.IngestionStatus;
import com.amineomrani.dbnomics.application.model.ProcessingMode;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * State and metrics of an ingestion execution, as exposed by the REST API.
 */
record IngestionResponse(long id,
                         ProcessingMode mode,
                         Integer chunkSize,
                         IngestionStatus status,
                         Instant startTime,
                         Instant endTime,
                         Long durationMillis,
                         long readCount,
                         long writeCount,
                         long filterCount,
                         long commitCount,
                         List<String> failures) {

    static IngestionResponse from(IngestionReport report) {
        return new IngestionResponse(
                report.executionId(),
                report.mode(),
                report.chunkSize(),
                report.status(),
                report.startTime(),
                report.endTime(),
                report.duration().map(Duration::toMillis).orElse(null),
                report.readCount(),
                report.writeCount(),
                report.filterCount(),
                report.commitCount(),
                report.failures());
    }
}
