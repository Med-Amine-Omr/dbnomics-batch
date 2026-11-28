package com.amineomrani.dbnomics.application.port.in;

import com.amineomrani.dbnomics.application.model.IngestionReport;

/**
 * Inbound port: restarts a failed ingestion from where it stopped.
 */
public interface RestartIngestionUseCase {

    /**
     * Restarts a failed or stopped ingestion in the background. The new execution resumes after the last
     * committed observation instead of starting over.
     *
     * @return the report of the new execution
     * @throws IngestionNotFoundException       if no execution has this identifier
     * @throws IngestionNotRestartableException if the execution did not fail or stop
     * @throws IngestionAlreadyRunningException if another ingestion is running
     */
    IngestionReport restart(long executionId);
}
