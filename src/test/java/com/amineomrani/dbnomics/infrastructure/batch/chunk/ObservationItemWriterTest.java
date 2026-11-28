package com.amineomrani.dbnomics.infrastructure.batch.chunk;

import com.amineomrani.dbnomics.application.port.out.ObservationRepository;
import com.amineomrani.dbnomics.domain.model.Frequency;
import com.amineomrani.dbnomics.domain.model.Observation;
import com.amineomrani.dbnomics.domain.model.ObservationId;
import com.amineomrani.dbnomics.domain.model.ObservationStatus;
import com.amineomrani.dbnomics.domain.model.ObservationValue;
import com.amineomrani.dbnomics.domain.model.Period;
import com.amineomrani.dbnomics.domain.model.ReportingArea;
import com.amineomrani.dbnomics.domain.model.SeriesKey;
import com.amineomrani.dbnomics.domain.model.UnitOfMeasure;
import com.amineomrani.dbnomics.infrastructure.batch.chunk.ObservationItemWriter;

import org.junit.jupiter.api.Test;
import org.springframework.batch.infrastructure.item.Chunk;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ObservationItemWriterTest {

    @Test
    void stores_the_whole_chunk_in_a_single_call() {
        RecordingRepository repository = new RecordingRepository();
        ObservationItemWriter writer = new ObservationItemWriter(repository);

        writer.write(new Chunk<>(observation("2024-01"), observation("2024-02"), observation("2024-03")));

        assertThat(repository.saveAllCalls).singleElement()
                .satisfies(batch -> assertThat(batch).hasSize(3));
        assertThat(repository.saveCalls).isZero();
    }

    private static Observation observation(String periodCode) {
        return new Observation(
                new ObservationId(new SeriesKey("Eurostat", "une_rt_m", "M.NSA.TOTAL.PC_ACT.T.FR"),
                        new Period(periodCode, Frequency.MONTHLY)),
                "name",
                ObservationValue.parse("7.1", new UnitOfMeasure("PC_ACT", null)),
                ObservationStatus.NORMAL,
                ReportingArea.of("FR", "France"),
                Map.of());
    }

    private static final class RecordingRepository implements ObservationRepository {

        private final List<List<Observation>> saveAllCalls = new ArrayList<>();
        private int saveCalls;

        @Override
        public void save(Observation observation) {
            saveCalls++;
        }

        @Override
        public void saveAll(List<Observation> observations) {
            saveAllCalls.add(observations);
        }
    }
}
