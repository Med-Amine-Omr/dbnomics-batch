package com.amineomrani.dbnomics.domain.model;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RawObservationTest {

    private static final SeriesKey SERIES = new SeriesKey("Eurostat", "une_rt_m", "M.NSA.TOTAL.PC_ACT.F.AT");

    @Test
    void knows_whether_the_provider_reported_a_value() {
        assertThat(raw("5.5").hasAmount()).isTrue();
        assertThat(raw(null).hasAmount()).isFalse();
        assertThat(raw(" ").hasAmount()).isFalse();
    }

    @Test
    void keeps_an_immutable_copy_of_the_dimensions() {
        Map<String, String> dimensions = new HashMap<>(Map.of("sex", "F"));
        RawObservation observation = new RawObservation(SERIES, "name", Frequency.MONTHLY, "2024-03",
                "5.5", null, "AT", "Austria", "PC_ACT", null, dimensions);

        dimensions.put("age", "TOTAL");

        assertThat(observation.dimensions()).containsExactly(Map.entry("sex", "F"));
        assertThatThrownBy(() -> observation.dimensions().put("age", "TOTAL"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void requires_the_fields_that_identify_and_classify_the_observation() {
        assertThatNullPointerException().isThrownBy(() -> new RawObservation(SERIES, "name", Frequency.MONTHLY,
                null, "5.5", null, "AT", null, "PC_ACT", null, Map.of()));
    }

    private static RawObservation raw(String rawAmount) {
        return new RawObservation(SERIES, "name", Frequency.MONTHLY, "2024-03",
                rawAmount, null, "AT", "Austria", "PC_ACT", null, Map.of());
    }
}
