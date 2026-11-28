package com.amineomrani.dbnomics.infrastructure.batch;

import java.util.Objects;
import java.util.UUID;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;

import com.amineomrani.dbnomics.application.model.ProcessingMode;
import com.amineomrani.dbnomics.application.port.out.IngestionJobLauncher;
import com.amineomrani.dbnomics.infrastructure.batch.chunk.ChunkIngestionJobConfiguration;

/**
 * {@link IngestionJobLauncher} starting the Spring Batch jobs through an
 * asynchronous {@link JobOperator}.
 */
class SpringBatchIngestionJobLauncher implements IngestionJobLauncher {

	static final String LAUNCH_ID_PARAMETER = "launchId";

	private final JobOperator asyncJobOperator;
	private final JobRepository jobRepository;
	private final Job sequentialIngestionJob;
	private final Job chunkIngestionJob;

	SpringBatchIngestionJobLauncher(JobOperator asyncJobOperator, JobRepository jobRepository,
			Job sequentialIngestionJob, Job chunkIngestionJob) {
		this.asyncJobOperator = Objects.requireNonNull(asyncJobOperator, "asyncJobOperator must not be null");
		this.jobRepository = Objects.requireNonNull(jobRepository, "jobRepository must not be null");
		this.sequentialIngestionJob = Objects.requireNonNull(sequentialIngestionJob,
				"sequentialIngestionJob must not be null");
		this.chunkIngestionJob = Objects.requireNonNull(chunkIngestionJob, "chunkIngestionJob must not be null");
	}

	@Override
	public long launch(ProcessingMode mode, Integer chunkSize) {
		Job job = mode == ProcessingMode.SEQUENTIAL ? sequentialIngestionJob : chunkIngestionJob;
		JobParametersBuilder parameters = new JobParametersBuilder().addString(LAUNCH_ID_PARAMETER,
				UUID.randomUUID().toString());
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
	
    /**
     * Spring Batch creates a new execution of the same job instance. The steps reopen their execution
     * context, so the reader resumes from the position saved at the last commit of the failed execution.
     */
    @Override
    public long restart(long executionId) {
        JobExecution failed = jobRepository.getJobExecution(executionId);
        if (failed == null) {
            throw new IllegalArgumentException("No job execution with id " + executionId);
        }
        try {
            return asyncJobOperator.restart(failed).getId();
        } catch (Exception e) {
            throw new IllegalStateException("Could not restart execution " + executionId, e);
        }
    }
}
