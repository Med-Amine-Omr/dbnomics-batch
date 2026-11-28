package com.amineomrani.dbnomics.application.service;

import java.util.Objects;

import com.amineomrani.dbnomics.application.model.IngestionComparison;
import com.amineomrani.dbnomics.application.model.IngestionReport;
import com.amineomrani.dbnomics.application.model.IngestionStatus;
import com.amineomrani.dbnomics.application.model.ProcessingMode;
import com.amineomrani.dbnomics.application.port.in.IngestionAlreadyRunningException;
import com.amineomrani.dbnomics.application.port.in.IngestionNotFoundException;
import com.amineomrani.dbnomics.application.port.in.IngestionNotRestartableException;
import com.amineomrani.dbnomics.application.port.in.IngestionReportUseCase;
import com.amineomrani.dbnomics.application.port.in.RestartIngestionUseCase;
import com.amineomrani.dbnomics.application.port.in.StartIngestionCommand;
import com.amineomrani.dbnomics.application.port.in.StartIngestionUseCase;
import com.amineomrani.dbnomics.application.port.out.IngestionHistory;
import com.amineomrani.dbnomics.application.port.out.IngestionJobLauncher;

/**
 * Implements the ingestion use cases on top of the job launcher and the execution history.
 *
 * <p>Only one ingestion may run at a time: both modes write to the same table, and running them
 * concurrently would distort their measured durations.
 */
public class IngestionService implements StartIngestionUseCase, RestartIngestionUseCase, IngestionReportUseCase {
	
    private final IngestionJobLauncher launcher;
    private final IngestionHistory history;

    public IngestionService(IngestionJobLauncher launcher, IngestionHistory history) {
        this.launcher = Objects.requireNonNull(launcher, "launcher must not be null");
        this.history = Objects.requireNonNull(history, "history must not be null");
    }

    @Override
    public IngestionReport get(long executionId) {
        return history.findById(executionId)
                .orElseThrow(() -> new IngestionNotFoundException("No ingestion with id " + executionId));
    }

    @Override
    public IngestionComparison compareLatest() {
        return IngestionComparison.of(latestCompleted(ProcessingMode.SEQUENTIAL), latestCompleted(ProcessingMode.CHUNK));
    }

    private IngestionReport latestCompleted(ProcessingMode mode) {
        return history.findLatestCompleted(mode)
                .orElseThrow(() -> new IngestionNotFoundException(
                        "No completed " + mode + " ingestion yet; run both modes before comparing them"));
    }
    
    @Override
    public IngestionReport start(StartIngestionCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        ensureNothingIsRunning();
        long executionId = launcher.launch(command.mode(), command.chunkSize());
        return get(executionId);
    }

    @Override
    public IngestionReport restart(long executionId) {
        IngestionReport failed = get(executionId);
        if (failed.status() != IngestionStatus.FAILED && failed.status() != IngestionStatus.STOPPED) {
            throw new IngestionNotRestartableException(
                    "Ingestion " + executionId + " is " + failed.status() + "; only a failed or stopped ingestion can be restarted");
        }
        ensureNothingIsRunning();
        return get(launcher.restart(executionId));
    }
    
    private void ensureNothingIsRunning() {
        if (history.isAnyRunning()) {
            throw new IngestionAlreadyRunningException(
                    "An ingestion is already running; wait for its completion before starting another one");
        }
    }
}
