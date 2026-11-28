package com.amineomrani.dbnomics.infrastructure.batch.sequential;

import com.amineomrani.dbnomics.application.port.out.ObservationRepository;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import com.amineomrani.dbnomics.domain.model.TransformationResult.Accepted;
import com.amineomrani.dbnomics.domain.model.TransformationResult.Rejected;
import com.amineomrani.dbnomics.domain.service.ObservationTransformer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;

import java.util.Objects;

/**
 * Sequential ingestion: each call reads, transforms and stores exactly one observation.
 *
 * <p>Spring Batch runs every call of {@link #execute} in its own transaction and calls it again as long as
 * it returns {@link RepeatStatus#CONTINUABLE}: one observation means one transaction and one commit.
 */
class SequentialIngestionTasklet implements Tasklet {

    private static final Logger log = LoggerFactory.getLogger(SequentialIngestionTasklet.class);

    private final ItemReader<RawObservation> reader;
    private final ObservationTransformer transformer;
    private final ObservationRepository repository;

    SequentialIngestionTasklet(ItemReader<RawObservation> reader,
                               ObservationTransformer transformer,
                               ObservationRepository repository) {
        this.reader = Objects.requireNonNull(reader, "reader must not be null");
        this.transformer = Objects.requireNonNull(transformer, "transformer must not be null");
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
        RawObservation raw = reader.read();
        if (raw == null) {
            return RepeatStatus.FINISHED;
        }
        contribution.incrementReadCount();

        switch (transformer.transform(raw)) {
            case Accepted accepted -> {
                repository.save(accepted.observation());
                contribution.incrementWriteCount(1);
            }
            case Rejected rejected -> {
                contribution.incrementFilterCount();
                log.debug("Rejected {}@{}: {}", raw.seriesKey(), raw.periodCode(), rejected.detail());
            }
        }
        return RepeatStatus.CONTINUABLE;
    }
}
