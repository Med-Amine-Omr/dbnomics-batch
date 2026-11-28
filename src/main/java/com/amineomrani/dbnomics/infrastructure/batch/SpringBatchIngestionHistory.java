package com.amineomrani.dbnomics.infrastructure.batch;

import com.amineomrani.dbnomics.application.model.IngestionReport;
import com.amineomrani.dbnomics.application.model.ProcessingMode;
import com.amineomrani.dbnomics.application.port.out.IngestionHistory;
import com.amineomrani.dbnomics.infrastructure.batch.chunk.ChunkIngestionJobConfiguration;
import com.amineomrani.dbnomics.infrastructure.batch.sequential.SequentialIngestionJobConfiguration;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.JobInstance;
import org.springframework.batch.core.repository.JobRepository;

import java.util.Comparator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * {@link IngestionHistory} read from the Spring Batch job repository (the {@code BATCH_*} tables).
 */
class SpringBatchIngestionHistory implements IngestionHistory {

    /** How many recent instances are inspected to find the latest completed execution. */
    private static final int RECENT_INSTANCES = 50;

    private static final Map<ProcessingMode, String> JOB_NAMES_BY_MODE = Map.of(
            ProcessingMode.SEQUENTIAL, SequentialIngestionJobConfiguration.JOB_NAME,
            ProcessingMode.CHUNK, ChunkIngestionJobConfiguration.JOB_NAME);

    private final JobRepository jobRepository;
    private final JobExecutionReportMapper mapper;

    SpringBatchIngestionHistory(JobRepository jobRepository, JobExecutionReportMapper mapper) {
        this.jobRepository = Objects.requireNonNull(jobRepository, "jobRepository must not be null");
        this.mapper = Objects.requireNonNull(mapper, "mapper must not be null");
    }

    @Override
    public Optional<IngestionReport> findById(long executionId) {
        return Optional.ofNullable(jobRepository.getJobExecution(executionId)).flatMap(mapper::toReport);
    }

    @Override
    public Optional<IngestionReport> findLatestCompleted(ProcessingMode mode) {
        String jobName = JOB_NAMES_BY_MODE.get(mode);
        return jobRepository.getJobInstances(jobName, 0, RECENT_INSTANCES).stream()
                .map(this::lastExecutionOf)
                .flatMap(Optional::stream)
                .filter(execution -> execution.getStatus() == BatchStatus.COMPLETED)
                .max(Comparator.comparing(JobExecution::getId))
                .flatMap(mapper::toReport);
    }

    @Override
    public boolean isAnyRunning() {
        return JOB_NAMES_BY_MODE.values().stream()
                .anyMatch(jobName -> !jobRepository.findRunningJobExecutions(jobName).isEmpty());
    }

    private Optional<JobExecution> lastExecutionOf(JobInstance instance) {
        return Optional.ofNullable(jobRepository.getLastJobExecution(instance));
    }
}
