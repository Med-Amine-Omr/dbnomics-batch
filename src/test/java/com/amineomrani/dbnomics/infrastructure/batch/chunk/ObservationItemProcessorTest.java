package com.amineomrani.dbnomics.infrastructure.batch.chunk;

import com.amineomrani.dbnomics.domain.model.Frequency;
import com.amineomrani.dbnomics.domain.model.Observation;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import com.amineomrani.dbnomics.domain.model.SeriesKey;
import com.amineomrani.dbnomics.domain.service.ObservationTransformer;
import com.amineomrani.dbnomics.infrastructure.batch.chunk.ObservationItemProcessor;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ObservationItemProcessorTest {

    private final ObservationItemProcessor processor = new ObservationItemProcessor(new ObservationTransformer());

    @Test
    void turns_a_valid_raw_observation_into_an_observation() {
        Observation observation = processor.process(raw("7.1"));

        assertThat(observation).isNotNull();
        assertThat(observation.period().code()).isEqualTo("2024-01");
    }

    @Test
    void returns_null_for_a_rejected_observation_so_that_spring_batch_filters_it() {
        assertThat(processor.process(raw(null))).isNull();
    }

    private static RawObservation raw(String amount) {
        return new RawObservation(new SeriesKey("Eurostat", "une_rt_m", "M.NSA.TOTAL.PC_ACT.T.FR"), "name",
                Frequency.MONTHLY, "2024-01", amount, null, "FR", "France", "PC_ACT", null, Map.of());
    }
}
