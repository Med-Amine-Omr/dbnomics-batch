package com.amineomrani.dbnomics.domain.model;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ObservationTest {

    private static final SeriesKey SERIES = new SeriesKey("Eurostat", "une_rt_m", "M.NSA.TOTAL.PC_ACT.F.AT");
    private static final UnitOfMeasure PERCENTAGE = new UnitOfMeasure("PC_ACT", null);
    private static final ReportingArea AUSTRIA = ReportingArea.of("AT", "Austria");

    @Test
    void two_observations_of_the_same_series_and_period_are_the_same_observation() {
        Observation published = observation("2024-03", "5.5", ObservationStatus.PROVISIONAL);
        Observation revised = observation("2024-03", "5.7", ObservationStatus.REVISED);

        assertThat(published).isEqualTo(revised).hasSameHashCodeAs(revised);
    }

    @Test
    void observations_of_different_periods_are_different() {
        assertThat(observation("2024-03", "5.5", ObservationStatus.NORMAL))
                .isNotEqualTo(observation("2024-04", "5.5", ObservationStatus.NORMAL));
    }

    @Test
    void exposes_its_series_and_period_through_its_identity() {
        Observation observation = observation("2024-03", "5.5", ObservationStatus.NORMAL);

        assertThat(observation.seriesKey()).isEqualTo(SERIES);
        assertThat(observation.period()).isEqualTo(new Period("2024-03", Frequency.MONTHLY));
        assertThat(observation).hasToString("Observation[Eurostat/une_rt_m/M.NSA.TOTAL.PC_ACT.F.AT@2024-03 = 5.5000 PC_ACT]");
    }

    private static Observation observation(String periodCode, String amount, ObservationStatus status) {
        return new Observation(
                new ObservationId(SERIES, new Period(periodCode, Frequency.MONTHLY)),
                "Unemployment rate - Females - Austria",
                ObservationValue.parse(amount, PERCENTAGE),
                status,
                AUSTRIA,
                Map.of("sex", "F"));
    }
}
