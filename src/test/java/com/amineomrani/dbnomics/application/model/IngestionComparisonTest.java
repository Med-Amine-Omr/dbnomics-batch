package com.amineomrani.dbnomics.application.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class IngestionComparisonTest {

    private static final Instant START = Instant.parse("2026-11-28T10:00:00Z");

    @Test
    void computes_the_speed_up_and_the_commit_reduction() {
        IngestionReport sequential = report(1, ProcessingMode.SEQUENTIAL, 9_000, 15_001);
        IngestionReport chunk = report(2, ProcessingMode.CHUNK, 1_200, 150);

        IngestionComparison comparison = IngestionComparison.of(sequential, chunk);

        assertThat(comparison.speedUp()).isEqualTo(7.5);
        assertThat(comparison.commitReduction()).isEqualTo(100.01);
        assertThat(comparison.sameInput()).isTrue();
    }

    @Test
    void flags_executions_that_did_not_process_the_same_input() {
        IngestionReport sequential = report(1, ProcessingMode.SEQUENTIAL, 9_000, 15_001);
        IngestionReport chunk = new IngestionReport(2, ProcessingMode.CHUNK, 100, IngestionStatus.COMPLETED,
                START, START.plusMillis(1_000), 10, 8, 2, 1, List.of());

        assertThat(IngestionComparison.of(sequential, chunk).sameInput()).isFalse();
    }

    @Test
    void rejects_executions_given_in_the_wrong_order() {
        IngestionReport sequential = report(1, ProcessingMode.SEQUENTIAL, 9_000, 15_001);
        IngestionReport chunk = report(2, ProcessingMode.CHUNK, 1_200, 150);

        assertThatIllegalArgumentException().isThrownBy(() -> IngestionComparison.of(chunk, sequential));
    }

    @Test
    void rejects_an_execution_that_is_not_finished() {
        IngestionReport running = new IngestionReport(2, ProcessingMode.CHUNK, 100, IngestionStatus.STARTED,
                START, null, 0, 0, 0, 0, List.of());

        assertThatIllegalArgumentException()
                .isThrownBy(() -> IngestionComparison.of(report(1, ProcessingMode.SEQUENTIAL, 9_000, 15_001), running));
    }

    private static IngestionReport report(long id, ProcessingMode mode, long durationMillis, long commits) {
        return new IngestionReport(id, mode, mode == ProcessingMode.CHUNK ? 100 : null, IngestionStatus.COMPLETED,
                START, START.plusMillis(durationMillis), 15_000, 14_200, 800, commits, List.of());
    }
}
