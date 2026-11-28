package com.amineomrani.dbnomics.infrastructure.batch;

import com.amineomrani.dbnomics.application.port.out.ObservationSource;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Batch components shared by the sequential and the chunk ingestion jobs.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(IngestionProperties.class)
class IngestionBatchConfiguration {

    /** Step-scoped: a new reader, with a fresh position, for every step execution. */
    @Bean
    @StepScope
    RawObservationReader rawObservationReader(ObservationSource source, IngestionProperties properties) {
        return new RawObservationReader(source, properties.toDatasetQuery(), properties.pageSize());
    }
}
