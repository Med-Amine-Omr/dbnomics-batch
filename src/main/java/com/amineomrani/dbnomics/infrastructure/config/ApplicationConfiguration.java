package com.amineomrani.dbnomics.infrastructure.config;

import com.amineomrani.dbnomics.application.port.out.IngestionHistory;
import com.amineomrani.dbnomics.application.port.out.IngestionJobLauncher;
import com.amineomrani.dbnomics.application.service.IngestionService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the application services (use cases) as Spring beans.
 */
@Configuration(proxyBeanMethods = false)
public class ApplicationConfiguration {

    @Bean
    IngestionService ingestionService(IngestionJobLauncher launcher, IngestionHistory history) {
        return new IngestionService(launcher, history);
    }
}
