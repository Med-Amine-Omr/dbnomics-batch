package com.amineomrani.dbnomics.infrastructure.batch.chunk;

import com.amineomrani.dbnomics.domain.model.Observation;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import com.amineomrani.dbnomics.domain.model.TransformationResult.Accepted;
import com.amineomrani.dbnomics.domain.model.TransformationResult.Rejected;
import com.amineomrani.dbnomics.domain.service.ObservationTransformer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.infrastructure.item.ItemProcessor;

import java.util.Objects;

/**
 * Applies the business rules to each raw observation of a chunk.
 *
 * <p>Returns {@code null} for a rejected observation: Spring Batch then filters it out of the chunk
 * and counts it in the step filter count.
 */
class ObservationItemProcessor implements ItemProcessor<RawObservation, Observation> {

    private static final Logger log = LoggerFactory.getLogger(ObservationItemProcessor.class);

    private final ObservationTransformer transformer;

    ObservationItemProcessor(ObservationTransformer transformer) {
        this.transformer = Objects.requireNonNull(transformer, "transformer must not be null");
    }

    @Override
    public Observation process(RawObservation raw) {
        return switch (transformer.transform(raw)) {
            case Accepted accepted -> accepted.observation();
            case Rejected rejected -> {
                log.debug("Rejected {}@{}: {}", raw.seriesKey(), raw.periodCode(), rejected.detail());
                yield null;
            }
        };
    }
}
