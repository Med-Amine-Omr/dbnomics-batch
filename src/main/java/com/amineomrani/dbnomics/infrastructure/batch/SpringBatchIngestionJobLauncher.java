package com.amineomrani.dbnomics.infrastructure.batch;

import com.amineomrani.dbnomics.application.model.ProcessingMode;
import com.amineomrani.dbnomics.application.port.out.IngestionJobLauncher;
import com.amineomrani.dbnomics.infrastructure.batch.chunk.ChunkIngestionJobConfiguration;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;

import java.util.Objects;
import java.util.UUID;

/**
 * {@link IngestionJobLauncher} starting the Spring Batch jobs through an asynchronous {@link JobOperator}.
 */
class SpringBatchIngestionJobLauncher implements IngestionJobLauncher {

    static final String LAUNCH_ID_PARAMETER = "launchId";

    private final JobOperator asyncJobOperator;
    private final Job sequentialIngestionJob;
    private final Job chunkIngestionJob;

    SpringBatchIngestionJobLauncher(JobOperator asyncJobOperator, Job sequentialIngestionJob, Job chunkIngestionJob) {
        this.asyncJobOperator = Objects.requireNonNull(asyncJobOperator, "asyncJobOperator must not be null");
        this.sequentialIngestionJob = Objects.requireNonNull(sequentialIngestionJob, "sequentialIngestionJob must not be null");
        this.chunkIngestionJob = Objects.requireNonNull(chunkIngestionJob, "chunkIngestionJob must not be null");
    }

    @Override
    public long launch(ProcessingMode mode, Integer chunkSize) {
        Job job = mode == ProcessingMode.SEQUENTIAL ? sequentialIngestionJob : chunkIngestionJob;
        JobParametersBuilder parameters = new JobParametersBuilder()
                .addString(LAUNCH_ID_PARAMETER, UUID.randomUUID().toString());
        if (chunkSize != null) {
            parameters.addLong(ChunkIngestionJobConfiguration.CHUNK_SIZE_PARAMETER, chunkSize.longValue());
        }
        return start(job, parameters.toJobParameters());
    }

    private long start(Job job, JobParameters parameters) {
        try {
            return asyncJobOperator.start(job, parameters).getId();
        } catch (Exception e) {
            throw new IllegalStateException("Could not launch " + job.getName(), e);
        }
    }
}
