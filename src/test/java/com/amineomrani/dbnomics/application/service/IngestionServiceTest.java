package com.amineomrani.dbnomics.application.service;

import com.amineomrani.dbnomics.application.model.IngestionComparison;
import com.amineomrani.dbnomics.application.model.IngestionReport;
import com.amineomrani.dbnomics.application.model.IngestionStatus;
import com.amineomrani.dbnomics.application.model.ProcessingMode;
import com.amineomrani.dbnomics.application.port.in.IngestionAlreadyRunningException;
import com.amineomrani.dbnomics.application.port.in.IngestionNotFoundException;
import com.amineomrani.dbnomics.application.port.in.StartIngestionCommand;
import com.amineomrani.dbnomics.application.port.out.IngestionHistory;
import com.amineomrani.dbnomics.application.port.out.IngestionJobLauncher;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IngestionServiceTest {

    private static final Instant START = Instant.parse("2026-11-28T10:00:00Z");

    private final FakeHistory history = new FakeHistory();
    private final List<String> launches = new ArrayList<>();
    private final IngestionJobLauncher launcher = (mode, chunkSize) -> {
        launches.add(mode + "/" + chunkSize);
        long id = launches.size();
        history.reports.put(id, report(id, mode, IngestionStatus.STARTING, null));
        return id;
    };
    private final IngestionService service = new IngestionService(launcher, history);

    @Test
    void launches_the_requested_ingestion_and_returns_its_report() {
        IngestionReport report = service.start(new StartIngestionCommand(ProcessingMode.CHUNK, 500));

        assertThat(launches).containsExactly("CHUNK/500");
        assertThat(report.executionId()).isEqualTo(1);
        assertThat(report.status()).isEqualTo(IngestionStatus.STARTING);
    }

    @Test
    void refuses_to_start_while_another_ingestion_is_running() {
        history.running = true;

        assertThatThrownBy(() -> service.start(new StartIngestionCommand(ProcessingMode.SEQUENTIAL, null)))
                .isInstanceOf(IngestionAlreadyRunningException.class);
        assertThat(launches).isEmpty();
    }

    @Test
    void reports_an_unknown_execution_as_not_found() {
        assertThatThrownBy(() -> service.get(42))
                .isInstanceOf(IngestionNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void compares_the_latest_completed_executions_of_both_modes() {
        history.latestCompleted.put(ProcessingMode.SEQUENTIAL, report(1, ProcessingMode.SEQUENTIAL, IngestionStatus.COMPLETED, 6_000L));
        history.latestCompleted.put(ProcessingMode.CHUNK, report(2, ProcessingMode.CHUNK, IngestionStatus.COMPLETED, 1_000L));

        IngestionComparison comparison = service.compareLatest();

        assertThat(comparison.sequential().executionId()).isEqualTo(1);
        assertThat(comparison.chunk().executionId()).isEqualTo(2);
        assertThat(comparison.speedUp()).isEqualTo(6.0);
    }

    @Test
    void cannot_compare_before_both_modes_have_completed_once() {
        history.latestCompleted.put(ProcessingMode.SEQUENTIAL, report(1, ProcessingMode.SEQUENTIAL, IngestionStatus.COMPLETED, 6_000L));

        assertThatThrownBy(service::compareLatest)
                .isInstanceOf(IngestionNotFoundException.class)
                .hasMessageContaining("CHUNK");
    }

    private static IngestionReport report(long id, ProcessingMode mode, IngestionStatus status, Long durationMillis) {
        Instant end = durationMillis == null ? null : START.plusMillis(durationMillis);
        return new IngestionReport(id, mode, null, status, START, end, 100, 90, 10,
                mode == ProcessingMode.SEQUENTIAL ? 101 : 1, List.of());
    }

    private static final class FakeHistory implements IngestionHistory {

        private final Map<Long, IngestionReport> reports = new HashMap<>();
        private final Map<ProcessingMode, IngestionReport> latestCompleted = new HashMap<>();
        private boolean running;

        @Override
        public Optional<IngestionReport> findById(long executionId) {
            return Optional.ofNullable(reports.get(executionId));
        }

        @Override
        public Optional<IngestionReport> findLatestCompleted(ProcessingMode mode) {
            return Optional.ofNullable(latestCompleted.get(mode));
        }

        @Override
        public boolean isAnyRunning() {
            return running;
        }
    }
}
