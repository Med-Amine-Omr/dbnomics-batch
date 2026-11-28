package com.amineomrani.dbnomics.infrastructure.batch.chunk;

import com.amineomrani.dbnomics.application.port.out.ObservationRepository;
import com.amineomrani.dbnomics.domain.model.Observation;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;

import java.util.List;
import java.util.Objects;

/**
 * Stores all the observations of a chunk at once, through {@link ObservationRepository#saveAll}.
 */
class ObservationItemWriter implements ItemWriter<Observation> {

    private final ObservationRepository repository;

    ObservationItemWriter(ObservationRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
    }

    @Override
    public void write(Chunk<? extends Observation> chunk) {
        repository.saveAll(List.copyOf(chunk.getItems()));
    }
}
