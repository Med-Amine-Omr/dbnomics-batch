package com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics;

import com.amineomrani.dbnomics.application.port.out.DatasetQuery;
import com.amineomrani.dbnomics.application.port.out.ObservationSource;
import com.amineomrani.dbnomics.application.port.out.ObservationSourceException;
import com.amineomrani.dbnomics.application.port.out.SourcePage;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RetryingObservationSourceTest {

    private static final DatasetQuery QUERY = DatasetQuery.wholeDataset("Eurostat", "une_rt_m");
    private static final SourcePage PAGE = new SourcePage(List.of(), 0, 0, 0);
    private static final DbnomicsProperties.Retry THREE_QUICK_RETRIES =
            new DbnomicsProperties.Retry(3, Duration.ofMillis(1), 2.0, Duration.ofMillis(5));

    private final AtomicInteger calls = new AtomicInteger();

    @Test
    void succeeds_when_a_retry_succeeds() {
        ObservationSource failingTwice = (query, offset, pageSize) -> {
            if (calls.incrementAndGet() <= 2) {
                throw new ObservationSourceException("DBnomics answered 503", true);
            }
            return PAGE;
        };

        SourcePage page = new RetryingObservationSource(failingTwice, THREE_QUICK_RETRIES).fetchPage(QUERY, 0, 50);

        assertThat(page).isSameAs(PAGE);
        assertThat(calls).hasValue(3);
    }

    @Test
    void rethrows_the_last_failure_once_the_retries_are_exhausted() {
        ObservationSource alwaysFailing = (query, offset, pageSize) -> {
            throw new ObservationSourceException("DBnomics answered 503 (call " + calls.incrementAndGet() + ")", true);
        };

        assertThatThrownBy(() -> new RetryingObservationSource(alwaysFailing, THREE_QUICK_RETRIES).fetchPage(QUERY, 0, 50))
                .isInstanceOf(ObservationSourceException.class)
                .hasMessageContaining("call 4");
        assertThat(calls).hasValue(4);
    }

    @Test
    void does_not_retry_a_failure_that_will_happen_again() {
        ObservationSource unknownDataset = (query, offset, pageSize) -> {
            calls.incrementAndGet();
            throw new ObservationSourceException("DBnomics answered 404", false);
        };

        assertThatThrownBy(() -> new RetryingObservationSource(unknownDataset, THREE_QUICK_RETRIES).fetchPage(QUERY, 0, 50))
                .isInstanceOf(ObservationSourceException.class)
                .hasMessageContaining("404");
        assertThat(calls).hasValue(1);
    }

    @Test
    void does_not_retry_when_retries_are_disabled() {
        ObservationSource alwaysFailing = (query, offset, pageSize) -> {
            calls.incrementAndGet();
            throw new ObservationSourceException("DBnomics answered 503", true);
        };
        DbnomicsProperties.Retry noRetry = new DbnomicsProperties.Retry(0, Duration.ofMillis(1), 1.0, Duration.ofMillis(1));

        assertThatThrownBy(() -> new RetryingObservationSource(alwaysFailing, noRetry).fetchPage(QUERY, 0, 50))
                .isInstanceOf(ObservationSourceException.class);
        assertThat(calls).hasValue(1);
    }
}
