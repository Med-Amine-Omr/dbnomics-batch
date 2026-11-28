package com.amineomrani.dbnomics.application.port.out;

import com.amineomrani.dbnomics.application.model.IngestionReport;
import com.amineomrani.dbnomics.application.model.ProcessingMode;

import java.util.Optional;

/**
 * Outbound port: past and running ingestion executions.
 */
public interface IngestionHistory {

    Optional<IngestionReport> findById(long executionId);

    /** The most recent completed execution in the given mode. */
    Optional<IngestionReport> findLatestCompleted(ProcessingMode mode);

    /** Whether an ingestion, in any mode, is currently running. */
    boolean isAnyRunning();
}
