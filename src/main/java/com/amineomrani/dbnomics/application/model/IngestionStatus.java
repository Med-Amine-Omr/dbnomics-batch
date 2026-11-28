package com.amineomrani.dbnomics.application.model;

/**
 * Lifecycle status of an ingestion execution.
 */
public enum IngestionStatus {
    STARTING, STARTED, STOPPING, STOPPED, FAILED, COMPLETED, ABANDONED, UNKNOWN;

    /** Whether the execution is still in progress. */
    public boolean isRunning() {
        return this == STARTING || this == STARTED || this == STOPPING;
    }
}
