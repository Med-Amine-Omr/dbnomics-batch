package com.amineomrani.dbnomics.application.port.in;

import com.amineomrani.dbnomics.application.model.ProcessingMode;

/**
 * Request to start an ingestion.
 *
 * @param mode      processing mode
 * @param chunkSize chunk size, only for the chunk mode; {@code null} to use the configured default
 */
public record StartIngestionCommand(ProcessingMode mode, Integer chunkSize) {

    /**
     * @throws InvalidIngestionCommandException if the mode is missing or the chunk size is invalid
     */
    public StartIngestionCommand {
        if (mode == null) {
            throw new InvalidIngestionCommandException("mode is required");
        }
        if (mode == ProcessingMode.SEQUENTIAL && chunkSize != null) {
            throw new InvalidIngestionCommandException("chunkSize only applies to the CHUNK mode");
        }
        if (chunkSize != null && chunkSize < 1) {
            throw new InvalidIngestionCommandException("chunkSize must be at least 1");
        }
    }
}
