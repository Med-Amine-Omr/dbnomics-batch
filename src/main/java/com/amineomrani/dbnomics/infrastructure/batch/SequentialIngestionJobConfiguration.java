package com.amineomrani.dbnomics.infrastructure.batch;

import com.amineomrani.dbnomics.application.port.out.ObservationRepository;
import com.amineomrani.dbnomics.domain.service.ObservationTransformer;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.job.parameters.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * Sequential ingestion job: a single tasklet step processing one observation per transaction.
 */
@Configuration(proxyBeanMethods = false)
class SequentialIngestionJobConfiguration {

    static final String JOB_NAME = "sequentialIngestionJob";
    static final String STEP_NAME = "sequentialIngestionStep";

    @Bean
    Job sequentialIngestionJob(JobRepository jobRepository,
                               PlatformTransactionManager transactionManager,
                               RawObservationReader rawObservationReader,
                               ObservationTransformer transformer,
                               ObservationRepository repository) {
        Step step = new StepBuilder(STEP_NAME, jobRepository)
                .tasklet(new SequentialIngestionTasklet(rawObservationReader, transformer, repository), transactionManager)
                .stream(rawObservationReader)
                .build();
        return new JobBuilder(JOB_NAME, jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(step)
                .build();
    }
}
