package com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

/**
 * Response of the DBnomics {@code GET /series/{provider}/{dataset}} endpoint.
 * Only the fields the adapter needs are mapped; any other field is ignored.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
record DbnomicsSeriesResponse(Dataset dataset, SeriesPage series) {

    /** Dataset metadata: labels of every dimension value. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Dataset(@JsonProperty("dimensions_values_labels") Map<String, Map<String, String>> dimensionValueLabels) {

        /** Label of a dimension value, or {@code null} if the dataset does not provide one. */
        String labelOf(String dimension, String value) {
            if (dimensionValueLabels == null) {
                return null;
            }
            Map<String, String> labels = dimensionValueLabels.get(dimension);
            return labels == null ? null : labels.get(value);
        }
    }

    /** One page of series. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record SeriesPage(List<Series> docs,
                      @JsonProperty("num_found") long numFound,
                      int offset,
                      int limit) {
    }

    /**
     * One series. Observations are stored in parallel arrays:
     * {@code period[i]}, {@code value[i]} and the i-th observation flag describe observation i.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Series(@JsonProperty("provider_code") String providerCode,
                  @JsonProperty("dataset_code") String datasetCode,
                  @JsonProperty("series_code") String seriesCode,
                  @JsonProperty("series_name") String seriesName,
                  @JsonProperty("@frequency") String frequency,
                  Map<String, String> dimensions,
                  List<String> period,
                  List<String> value,
                  @JsonProperty("observations_attributes") List<List<Object>> observationsAttributes) {
    }
}
