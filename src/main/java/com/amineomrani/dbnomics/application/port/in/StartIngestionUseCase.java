package com.amineomrani.dbnomics.application.port.in;

import com.amineomrani.dbnomics.application.model.IngestionReport;

/**
 * Inbound port: starts an ingestion in the background.
 */
public interface StartIngestionUseCase {

    /**
     * Starts an ingestion and returns immediately, without waiting for its completion.
     *
     * @return the report of the execution just started
     * @throws IngestionAlreadyRunningException if another ingestion is running
     */
    IngestionReport start(StartIngestionCommand command);
}
