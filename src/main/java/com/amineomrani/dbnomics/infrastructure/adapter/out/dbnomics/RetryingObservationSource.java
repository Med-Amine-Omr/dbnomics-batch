package com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics;

import com.amineomrani.dbnomics.application.port.out.DatasetQuery;
import com.amineomrani.dbnomics.application.port.out.ObservationSource;
import com.amineomrani.dbnomics.application.port.out.ObservationSourceException;
import com.amineomrani.dbnomics.application.port.out.SourcePage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.retry.RetryListener;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryState;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.core.retry.Retryable;

import java.util.Objects;

/**
 * Decorator retrying the calls of another {@link ObservationSource} that fail with a retryable
 * {@link ObservationSourceException}, with an exponential back-off.
 *
 * <p>Once the retries are exhausted, or for a non-retryable failure, the last exception is rethrown unchanged.
 */
class RetryingObservationSource implements ObservationSource {

    private static final Logger log = LoggerFactory.getLogger(RetryingObservationSource.class);

    private final ObservationSource delegate;
    private final RetryTemplate retryTemplate;

    RetryingObservationSource(ObservationSource delegate, DbnomicsProperties.Retry settings) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
        Objects.requireNonNull(settings, "settings must not be null");
        RetryPolicy policy = RetryPolicy.builder()
                .predicate(RetryingObservationSource::isRetryable)
                .maxRetries(settings.maxRetries())
                .delay(settings.delay())
                .multiplier(settings.multiplier())
                .maxDelay(settings.maxDelay())
                .build();
        this.retryTemplate = new RetryTemplate(policy);
        this.retryTemplate.setRetryListener(new LoggingRetryListener());
    }

    @Override
    public SourcePage fetchPage(DatasetQuery query, int offset, int pageSize) {
        return retryTemplate.invoke(() -> delegate.fetchPage(query, offset, pageSize));
    }

    private static boolean isRetryable(Throwable failure) {
        return failure instanceof ObservationSourceException sourceFailure && sourceFailure.isRetryable();
    }

    private static final class LoggingRetryListener implements RetryListener {

        @Override
        public void beforeRetry(RetryPolicy retryPolicy, Retryable<?> retryable, RetryState retryState) {
            log.warn("Retrying the observation source (retry {}) after: {}",
                    retryState.getRetryCount() + 1, retryState.getLastException().getMessage());
        }
    }
}
