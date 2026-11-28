package com.amineomrani.dbnomics.application.port.in;

import com.amineomrani.dbnomics.application.model.IngestionComparison;
import com.amineomrani.dbnomics.application.model.IngestionReport;

/**
 * Inbound port: reports on ingestion executions.
 */
public interface IngestionReportUseCase {

    /**
     * @throws IngestionNotFoundException if no execution has this identifier
     */
    IngestionReport get(long executionId);

    /**
     * Compares the latest completed sequential execution with the latest completed chunk execution.
     *
     * @throws IngestionNotFoundException if one of the two modes has no completed execution
     */
    IngestionComparison compareLatest();
}
