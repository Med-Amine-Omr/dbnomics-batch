package com.amineomrani.dbnomics.application.port.out;

import com.amineomrani.dbnomics.domain.model.Observation;

import java.util.List;

/**
 * Outbound port: stores observations.
 *
 * <p>Storing an observation whose identity (series and period) already exists replaces it,
 * so that running the same ingestion twice does not create duplicates.
 */
public interface ObservationRepository {

    /** Stores one observation, replacing any observation with the same identity. */
    void save(Observation observation);

    /**
     * Stores several observations, replacing any observation with the same identity.
     * Implementations should override this method to write all observations in one round trip.
     */
    default void saveAll(List<Observation> observations) {
        observations.forEach(this::save);
    }
}
