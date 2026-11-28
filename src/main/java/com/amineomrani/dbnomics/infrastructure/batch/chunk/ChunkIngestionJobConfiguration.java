package com.amineomrani.dbnomics.infrastructure.batch.chunk;

import org.springframework.batch.core.configuration.annotation.JobScope;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import com.amineomrani.dbnomics.application.port.out.ObservationRepository;
import com.amineomrani.dbnomics.domain.model.Observation;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import com.amineomrani.dbnomics.domain.service.ObservationTransformer;
import com.amineomrani.dbnomics.infrastructure.batch.IngestionFailureListener;
import com.amineomrani.dbnomics.infrastructure.batch.IngestionJobLoggingListener;
import com.amineomrani.dbnomics.infrastructure.batch.IngestionProperties;
import com.amineomrani.dbnomics.infrastructure.batch.RawObservationReader;

/**
 * Chunk ingestion job: observations are read and transformed one by one, then written
 * {@code chunkSize} at a time, one transaction per chunk.
 *
 * <p>The chunk size can be set per execution with the {@code chunkSize} job parameter;
 * {@code ingestion.chunk-size} is used otherwise.
 */
@Configuration(proxyBeanMethods = false)
public class ChunkIngestionJobConfiguration {

    public static final String JOB_NAME = "chunkIngestionJob";
    static final String STEP_NAME = "chunkIngestionStep";
    public static final String CHUNK_SIZE_PARAMETER = "chunkSize";

    @Bean
    Job chunkIngestionJob(JobRepository jobRepository, @Qualifier(STEP_NAME) Step chunkIngestionStep) {
        return new JobBuilder(JOB_NAME, jobRepository)
                .listener(new IngestionJobLoggingListener())
                .start(chunkIngestionStep)
                .build();
    }

    /**
     * Job-scoped so that a new step, with the chunk size of the current execution, is built for every run.
     */
    @Bean(STEP_NAME)
    @JobScope
    Step chunkIngestionStep(@Value("#{jobParameters['" + CHUNK_SIZE_PARAMETER + "']}") Long chunkSizeParameter,
                            IngestionProperties properties,
                            JobRepository jobRepository,
                            PlatformTransactionManager transactionManager,
                            RawObservationReader rawObservationReader,
                            ObservationTransformer transformer,
                            ObservationRepository repository) {
        int chunkSize = chunkSizeParameter != null ? Math.toIntExact(chunkSizeParameter) : properties.chunkSize();
        if (chunkSize < 1) {
            throw new IllegalArgumentException("chunkSize must be >= 1, was " + chunkSize);
        }
        return new StepBuilder(STEP_NAME, jobRepository)
                .<RawObservation, Observation>chunk(chunkSize)
                .transactionManager(transactionManager)
                .reader(rawObservationReader)
                .processor(new ObservationItemProcessor(transformer))
                .writer(new ObservationItemWriter(repository))
                .listener(new IngestionFailureListener())
                .build();
    }
}
