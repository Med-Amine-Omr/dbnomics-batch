package com.amineomrani.dbnomics.domain.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ObservationStatusTest {

    @ParameterizedTest(name = "flag ''{0}'' means {1}")
    @CsvSource({
            "b, BREAK_IN_SERIES",
            "d, DEFINITION_DIFFERS",
            "e, ESTIMATED",
            "p, PROVISIONAL",
            "r, REVISED",
            "u, LOW_RELIABILITY",
            "P, PROVISIONAL"
    })
    void maps_a_known_flag_to_its_status(String flag, ObservationStatus expected) {
        assertThat(ObservationStatus.fromFlag(flag)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void treats_a_missing_flag_as_normal(String flag) {
        assertThat(ObservationStatus.fromFlag(flag)).isEqualTo(ObservationStatus.NORMAL);
    }

    @ParameterizedTest
    @ValueSource(strings = {"x", "bp"})
    void treats_an_unknown_flag_as_other(String flag) {
        assertThat(ObservationStatus.fromFlag(flag)).isEqualTo(ObservationStatus.OTHER);
    }
}
