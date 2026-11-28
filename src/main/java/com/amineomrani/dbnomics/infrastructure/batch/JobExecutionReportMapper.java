package com.amineomrani.dbnomics.infrastructure.batch;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.step.StepExecution;

import com.amineomrani.dbnomics.application.model.IngestionReport;
import com.amineomrani.dbnomics.application.model.IngestionStatus;
import com.amineomrani.dbnomics.application.model.ProcessingMode;
import com.amineomrani.dbnomics.infrastructure.batch.chunk.ChunkIngestionJobConfiguration;
import com.amineomrani.dbnomics.infrastructure.batch.sequential.SequentialIngestionJobConfiguration;

/**
 * Translates Spring Batch executions into application {@link IngestionReport}s.
 */
class JobExecutionReportMapper {

    static final Map<String, ProcessingMode> MODES_BY_JOB_NAME = Map.of(
            SequentialIngestionJobConfiguration.JOB_NAME, ProcessingMode.SEQUENTIAL,
            ChunkIngestionJobConfiguration.JOB_NAME, ProcessingMode.CHUNK);

    private final int defaultChunkSize;

    JobExecutionReportMapper(int defaultChunkSize) {
        this.defaultChunkSize = defaultChunkSize;
    }

    /** Empty for an execution of a job that is not an ingestion job. */
    Optional<IngestionReport> toReport(JobExecution execution) {
        ProcessingMode mode = MODES_BY_JOB_NAME.get(execution.getJobInstance().getJobName());
        if (mode == null) {
            return Optional.empty();
        }
        Optional<StepExecution> step = execution.getStepExecutions().stream().findFirst();
        return Optional.of(new IngestionReport(
                execution.getId(),
                mode,
                mode == ProcessingMode.CHUNK ? chunkSizeOf(execution) : null,
                IngestionStatus.valueOf(execution.getStatus().name()),
                toInstant(execution.getStartTime()),
                toInstant(execution.getEndTime()),
                step.map(StepExecution::getReadCount).orElse(0L),
                step.map(StepExecution::getWriteCount).orElse(0L),
                step.map(StepExecution::getFilterCount).orElse(0L),
                step.map(StepExecution::getCommitCount).orElse(0L),
                failuresOf(execution)));
    }

    private int chunkSizeOf(JobExecution execution) {
        Long parameter = execution.getJobParameters().getLong(ChunkIngestionJobConfiguration.CHUNK_SIZE_PARAMETER);
        return parameter != null ? Math.toIntExact(parameter) : defaultChunkSize;
    }

    /** Root causes recorded by {@link IngestionFailureListener} for the failed steps. */
    private static List<String> failuresOf(JobExecution execution) {
        return execution.getStepExecutions().stream()
                .filter(step -> step.getStatus() == BatchStatus.FAILED)
                .map(step -> step.getExecutionContext().getString(IngestionFailureListener.ROOT_CAUSE_KEY,
                        step.getExitStatus().getExitCode()))
                .toList();
    }

    /** Spring Batch stores local date-times in the JVM time zone. */
    private static Instant toInstant(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.atZone(ZoneId.systemDefault()).toInstant();
    }
}
