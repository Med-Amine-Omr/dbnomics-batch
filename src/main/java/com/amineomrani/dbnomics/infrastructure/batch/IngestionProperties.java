package com.amineomrani.dbnomics.infrastructure.batch;

import com.amineomrani.dbnomics.application.port.out.DatasetQuery;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Map;

/**
 * What to ingest, bound from the {@code ingestion.*} properties.
 *
 * @param providerCode     provider of the dataset
 * @param datasetCode      dataset to ingest
 * @param dimensionFilters accepted values per dimension, for example {@code geo: [FR, DE]}; empty for the whole dataset
 * @param pageSize         number of series read per call to the source (DBnomics accepts at most 1000)
 */
@Validated
@ConfigurationProperties(prefix = "ingestion")
public record IngestionProperties(
        @NotBlank @DefaultValue("Eurostat") String providerCode,
        @NotBlank @DefaultValue("une_rt_m") String datasetCode,
        Map<String, List<String>> dimensionFilters,
        @Min(1) @DefaultValue("100") int chunkSize,
        @Min(1) @Max(1000) @DefaultValue("50") int pageSize) {

    DatasetQuery toDatasetQuery() {
        return new DatasetQuery(providerCode, datasetCode, dimensionFilters);
    }
}
