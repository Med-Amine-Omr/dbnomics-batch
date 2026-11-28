package com.amineomrani.dbnomics.infrastructure.batch;

import org.springframework.batch.core.configuration.support.MapJobRegistry;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.launch.support.TaskExecutorJobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;

import com.amineomrani.dbnomics.application.port.out.IngestionHistory;
import com.amineomrani.dbnomics.application.port.out.IngestionJobLauncher;
import com.amineomrani.dbnomics.infrastructure.batch.chunk.ChunkIngestionJobConfiguration;
import com.amineomrani.dbnomics.infrastructure.batch.sequential.SequentialIngestionJobConfiguration;

/**
 * Exposes the Spring Batch jobs behind the {@link IngestionJobLauncher} and {@link IngestionHistory} ports.
 */
@Configuration(proxyBeanMethods = false)
class IngestionAdapterConfiguration {

    /**
     * Uses its own asynchronous job operator: the auto-configured one runs jobs synchronously, which suits
     * command-line launches and tests, but would block an HTTP request for the whole ingestion.
     * Its job registry holds both jobs: a restart looks the job up by its name.
     */
    @Bean
    IngestionJobLauncher ingestionJobLauncher(JobRepository jobRepository,
                                              @Qualifier(SequentialIngestionJobConfiguration.JOB_NAME) Job sequentialIngestionJob,
                                              @Qualifier(ChunkIngestionJobConfiguration.JOB_NAME) Job chunkIngestionJob) throws Exception {
        MapJobRegistry jobRegistry = new MapJobRegistry();
        jobRegistry.register(sequentialIngestionJob);
        jobRegistry.register(chunkIngestionJob);

        TaskExecutorJobOperator asyncJobOperator = new TaskExecutorJobOperator();
        asyncJobOperator.setJobRepository(jobRepository);
        asyncJobOperator.setJobRegistry(jobRegistry);
        asyncJobOperator.setTaskExecutor(new SimpleAsyncTaskExecutor("ingestion-"));
        asyncJobOperator.afterPropertiesSet();
        return new SpringBatchIngestionJobLauncher(asyncJobOperator, jobRepository, sequentialIngestionJob, chunkIngestionJob);
    }

    @Bean
    IngestionHistory ingestionHistory(JobRepository jobRepository, IngestionProperties properties) {
        return new SpringBatchIngestionHistory(jobRepository, new JobExecutionReportMapper(properties.chunkSize()));
    }
}
