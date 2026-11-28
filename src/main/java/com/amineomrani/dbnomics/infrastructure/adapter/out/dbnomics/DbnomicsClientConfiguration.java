package com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics;

import com.amineomrani.dbnomics.application.port.out.ObservationSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;

/**
 * Wires the DBnomics adapter: a dedicated {@link RestClient} and the {@link ObservationSource} implementation.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(DbnomicsProperties.class)
class DbnomicsClientConfiguration {

    @Bean
    ObservationSource dbnomicsObservationSource(RestClient.Builder restClientBuilder,
                                                JsonMapper jsonMapper,
                                                DbnomicsProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.connectTimeout())
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());

        RestClient restClient = restClientBuilder
                .baseUrl(properties.baseUrl().toString())
                .requestFactory(requestFactory)
                .build();
        return new DbnomicsObservationSource(restClient, jsonMapper);
    }
}
