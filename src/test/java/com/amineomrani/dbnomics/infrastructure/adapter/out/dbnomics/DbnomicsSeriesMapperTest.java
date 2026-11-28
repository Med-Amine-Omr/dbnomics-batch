package com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics;

import com.amineomrani.dbnomics.domain.model.Frequency;
import com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics.DbnomicsSeriesResponse.Dataset;
import com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics.DbnomicsSeriesResponse.Series;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DbnomicsSeriesMapperTest {

    private static final Dataset NO_LABELS = new Dataset(Map.of());

    private final DbnomicsSeriesMapper mapper = new DbnomicsSeriesMapper();

    @ParameterizedTest(name = "''{0}'' is {1}")
    @CsvSource({
            "annual,    ANNUAL,      2024",
            "bi-annual, SEMI_ANNUAL, 2024-S1",
            "quarterly, QUARTERLY,   2024-Q1",
            "monthly,   MONTHLY,     2024-01",
            "weekly,    WEEKLY,      2024-W01",
            "daily,     DAILY,       2024-01-15"
    })
    void translates_dbnomics_frequencies(String dbnomicsFrequency, Frequency expected, String period) {
        Series series = series(dbnomicsFrequency, Map.of("geo", "FR", "unit", "PC_ACT"), List.of(period), List.of("1.0"));

        assertThat(mapper.toRawObservations(List.of(series), NO_LABELS))
                .singleElement()
                .satisfies(observation -> assertThat(observation.frequency()).isEqualTo(expected));
    }

    @Test
    void skips_a_series_with_an_unsupported_frequency() {
        Series series = series("bi-monthly", Map.of("geo", "FR", "unit", "PC_ACT"), List.of("2024-B1"), List.of("1.0"));

        assertThat(mapper.toRawObservations(List.of(series), NO_LABELS)).isEmpty();
    }

    @Test
    void skips_a_series_without_area_or_unit_dimension() {
        Series withoutArea = series("monthly", Map.of("unit", "PC_ACT"), List.of("2024-01"), List.of("1.0"));
        Series withoutUnit = series("monthly", Map.of("geo", "FR"), List.of("2024-01"), List.of("1.0"));

        assertThat(mapper.toRawObservations(List.of(withoutArea, withoutUnit), NO_LABELS)).isEmpty();
    }

    @Test
    void skips_a_series_whose_arrays_have_different_lengths() {
        Series broken = series("monthly", Map.of("geo", "FR", "unit", "PC_ACT"), List.of("2024-01", "2024-02"), List.of("1.0"));
        Series valid = series("monthly", Map.of("geo", "DE", "unit", "PC_ACT"), List.of("2024-01"), List.of("2.0"));

        assertThat(mapper.toRawObservations(List.of(broken, valid), NO_LABELS))
                .singleElement()
                .satisfies(observation -> assertThat(observation.areaCode()).isEqualTo("DE"));
    }

    @Test
    void leaves_labels_empty_when_the_dataset_has_none() {
        Series series = series("monthly", Map.of("geo", "FR", "unit", "PC_ACT"), List.of("2024-01"), List.of("1.0"));

        assertThat(mapper.toRawObservations(List.of(series), NO_LABELS))
                .singleElement()
                .satisfies(observation -> {
                    assertThat(observation.areaLabel()).isNull();
                    assertThat(observation.unitLabel()).isNull();
                });
    }

    private static Series series(String frequency, Map<String, String> dimensions, List<String> periods, List<String> values) {
        return new Series("Eurostat", "une_rt_m", "CODE", "name", frequency, dimensions, periods, values, null);
    }
}
