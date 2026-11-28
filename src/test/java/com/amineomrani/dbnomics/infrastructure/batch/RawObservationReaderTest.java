package com.amineomrani.dbnomics.infrastructure.batch;

import com.amineomrani.dbnomics.application.port.out.DatasetQuery;
import com.amineomrani.dbnomics.application.port.out.ObservationSource;
import com.amineomrani.dbnomics.application.port.out.SourcePage;
import com.amineomrani.dbnomics.domain.model.Frequency;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import com.amineomrani.dbnomics.domain.model.SeriesKey;
import org.junit.jupiter.api.Test;
import org.springframework.batch.infrastructure.item.ExecutionContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RawObservationReaderTest {

    private static final DatasetQuery QUERY = DatasetQuery.wholeDataset("Eurostat", "une_rt_m");

    /** Three pages of two series each: offsets 0, 2 and 4, five series in total. */
    private final ObservationSource threePages = (query, offset, pageSize) -> switch (offset) {
        case 0 -> new SourcePage(List.of(raw("A", "2024-01"), raw("A", "2024-02"), raw("B", "2024-01")), 0, 2, 5);
        case 2 -> new SourcePage(List.of(), 2, 2, 5);
        case 4 -> new SourcePage(List.of(raw("E", "2024-01")), 4, 1, 5);
        default -> throw new IllegalStateException("unexpected offset " + offset);
    };

    @Test
    void reads_every_observation_of_every_page_then_returns_null() {
        RawObservationReader reader = new RawObservationReader(threePages, QUERY, 2);
        reader.open(new ExecutionContext());

        assertThat(readAll(reader)).containsExactly("A@2024-01", "A@2024-02", "B@2024-01", "E@2024-01");
        assertThat(reader.read()).isNull();
    }

    @Test
    void requests_pages_with_the_configured_size_and_successive_offsets() {
        List<String> calls = new ArrayList<>();
        ObservationSource recording = (query, offset, pageSize) -> {
            calls.add(offset + "/" + pageSize);
            return threePages.fetchPage(query, offset, pageSize);
        };
        RawObservationReader reader = new RawObservationReader(recording, QUERY, 2);
        reader.open(new ExecutionContext());

        readAll(reader);

        assertThat(calls).containsExactly("0/2", "2/2", "4/2");
    }

    @Test
    void resumes_after_the_last_saved_position() {
        RawObservationReader firstRun = new RawObservationReader(threePages, QUERY, 2);
        ExecutionContext context = new ExecutionContext();
        firstRun.open(context);
        firstRun.read();
        firstRun.read();
        firstRun.update(context);
        firstRun.close();

        RawObservationReader restarted = new RawObservationReader(threePages, QUERY, 2);
        restarted.open(context);

        assertThat(readAll(restarted)).containsExactly("B@2024-01", "E@2024-01");
    }

    private static List<String> readAll(RawObservationReader reader) {
        List<String> read = new ArrayList<>();
        for (RawObservation raw = reader.read(); raw != null; raw = reader.read()) {
            read.add(raw.seriesKey().seriesCode() + "@" + raw.periodCode());
        }
        return read;
    }

    private static RawObservation raw(String seriesCode, String periodCode) {
        return new RawObservation(new SeriesKey("Eurostat", "une_rt_m", seriesCode), "name", Frequency.MONTHLY,
                periodCode, "5.0", null, "FR", "France", "PC_ACT", null, Map.of());
    }
}
