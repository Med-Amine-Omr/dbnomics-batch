package com.amineomrani.dbnomics.application.model;

/**
 * How an ingestion processes the observations.
 */
public enum ProcessingMode {

    /** One observation per transaction. */
    SEQUENTIAL,

    /** Observations written in batches, one transaction per chunk. */
    CHUNK
}
