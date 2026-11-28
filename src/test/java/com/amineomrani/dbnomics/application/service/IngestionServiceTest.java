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
import com.amineomrani.dbnomics.application.port.in.IngestionNotRestartableException;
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
    private final IngestionJobLauncher launcher = new IngestionJobLauncher() {
        @Override
        public long launch(ProcessingMode mode, Integer chunkSize) {
            launches.add(mode + "/" + chunkSize);
            return register(mode);
        }

        @Override
        public long restart(long executionId) {
            launches.add("restart/" + executionId);
            return register(history.reports.get(executionId).mode());
        }

        private long register(ProcessingMode mode) {
            long id = history.reports.size() + 100;
            history.reports.put(id, report(id, mode, IngestionStatus.STARTING, null));
            return id;
        }
    };
    private final IngestionService service = new IngestionService(launcher, history);

    @Test
    void launches_the_requested_ingestion_and_returns_its_report() {
        IngestionReport report = service.start(new StartIngestionCommand(ProcessingMode.CHUNK, 500));

        assertThat(launches).containsExactly("CHUNK/500");
        assertThat(report.executionId()).isEqualTo(1);
        assertThat(report.status()).isEqualTo(IngestionStatus.STARTING);
        assertThat(report.executionId()).isEqualTo(100);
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
    
    @Test
    void restarts_a_failed_ingestion() {
        history.reports.put(7L, report(7, ProcessingMode.CHUNK, IngestionStatus.FAILED, 500L));

        IngestionReport restarted = service.restart(7);

        assertThat(launches).containsExactly("restart/7");
        assertThat(restarted.status()).isEqualTo(IngestionStatus.STARTING);
        assertThat(restarted.mode()).isEqualTo(ProcessingMode.CHUNK);
    }

    @Test
    void refuses_to_restart_an_ingestion_that_did_not_fail() {
        history.reports.put(7L, report(7, ProcessingMode.CHUNK, IngestionStatus.COMPLETED, 500L));

        assertThatThrownBy(() -> service.restart(7))
                .isInstanceOf(IngestionNotRestartableException.class)
                .hasMessageContaining("COMPLETED");
        assertThat(launches).isEmpty();
    }

    @Test
    void refuses_to_restart_while_another_ingestion_is_running() {
        history.reports.put(7L, report(7, ProcessingMode.CHUNK, IngestionStatus.FAILED, 500L));
        history.running = true;

        assertThatThrownBy(() -> service.restart(7)).isInstanceOf(IngestionAlreadyRunningException.class);
        assertThat(launches).isEmpty();
    }
}
