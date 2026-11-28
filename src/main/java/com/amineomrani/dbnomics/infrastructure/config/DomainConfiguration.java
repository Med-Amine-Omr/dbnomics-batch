package com.amineomrani.dbnomics.infrastructure.config;

import com.amineomrani.dbnomics.domain.service.ObservationTransformer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares domain services as Spring beans. The domain itself has no Spring annotations.
 */
@Configuration(proxyBeanMethods = false)
public class DomainConfiguration {

    @Bean
    ObservationTransformer observationTransformer() {
        return new ObservationTransformer();
    }
}
