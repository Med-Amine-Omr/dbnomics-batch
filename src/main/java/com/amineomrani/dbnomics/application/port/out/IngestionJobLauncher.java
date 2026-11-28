package com.amineomrani.dbnomics.application.port.out;

import com.amineomrani.dbnomics.application.model.ProcessingMode;

/**
 * Outbound port: launches an ingestion job in the background.
 */
public interface IngestionJobLauncher {

    /**
     * Launches an ingestion and returns as soon as it is registered.
     *
     * @param mode      processing mode
     * @param chunkSize chunk size in chunk mode, {@code null} for the default
     * @return the identifier of the new execution
     */
    long launch(ProcessingMode mode, Integer chunkSize);
}
