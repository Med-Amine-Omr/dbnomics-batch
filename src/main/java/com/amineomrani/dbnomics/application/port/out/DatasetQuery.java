package com.amineomrani.dbnomics.application.port.out;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Selects the series of a dataset to ingest.
 *
 * @param providerCode     provider code, for example {@code Eurostat}
 * @param datasetCode      dataset code, for example {@code une_rt_m}
 * @param dimensionFilters accepted values per dimension, for example {@code geo=[FR, DE]};
 *                         an empty map selects every series of the dataset
 */
public record DatasetQuery(String providerCode, String datasetCode, Map<String, List<String>> dimensionFilters) {

    public DatasetQuery {
        Objects.requireNonNull(providerCode, "providerCode must not be null");
        Objects.requireNonNull(datasetCode, "datasetCode must not be null");
        if (providerCode.isBlank() || datasetCode.isBlank()) {
            throw new IllegalArgumentException("providerCode and datasetCode must not be blank");
        }
        dimensionFilters = dimensionFilters == null ? Map.of() : Map.copyOf(dimensionFilters);
    }

    /** Selects every series of a dataset. */
    public static DatasetQuery wholeDataset(String providerCode, String datasetCode) {
        return new DatasetQuery(providerCode, datasetCode, Map.of());
    }
}
