package com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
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
 * @param retry          how transient failures are retried
 */
@Validated
@ConfigurationProperties(prefix = "dbnomics")
public record DbnomicsProperties(
        @NotNull URI baseUrl,
        @NotNull @DefaultValue("5s") Duration connectTimeout,
        @NotNull @DefaultValue("30s") Duration readTimeout,
        @Valid @NotNull @DefaultValue Retry retry) {

    /**
     * Exponential back-off: the n-th retry waits {@code delay * multiplier^(n-1)}, at most {@code maxDelay}.
     *
     * @param maxRetries attempts after the first one; 0 disables retries
     * @param delay      wait before the first retry
     * @param multiplier growth factor of the wait between two retries
     * @param maxDelay   longest wait between two retries
     */
    public record Retry(
            @Min(0) @DefaultValue("3") long maxRetries,
            @NotNull @DefaultValue("1s") Duration delay,
            @DecimalMin("1.0") @DefaultValue("2.0") double multiplier,
            @NotNull @DefaultValue("10s") Duration maxDelay) {
    }
}
