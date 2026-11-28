package com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;

/**
 * Settings of the DBnomics API client, bound from the {@code dbnomics.*} properties.
 *
 * @param baseUrl        root URL of the API, including its version
 * @param connectTimeout maximum time to establish a connection
 * @param readTimeout    maximum time to wait for a response
 * @param pageSize       number of series requested per call (DBnomics accepts at most 1000)
 */
@Validated
@ConfigurationProperties(prefix = "dbnomics")
public record DbnomicsProperties(
        @NotNull URI baseUrl,
        @NotNull @DefaultValue("5s") Duration connectTimeout,
        @NotNull @DefaultValue("30s") Duration readTimeout,
        @Min(1) @Max(1000) @DefaultValue("50") int pageSize) {
}
