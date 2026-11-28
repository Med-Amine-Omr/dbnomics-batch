package com.amineomrani.dbnomics.domain.model;

import java.util.Map;
import java.util.Objects;

/**
 * A validated and normalized observation of a time series. Aggregate root of the domain.
 *
 * <p>An observation is an entity: it is identified by its {@link ObservationId}
 * (series and period), not by its attributes. Two observations with the same identity
 * are the same observation, even if one carries a revised value.
 */
public final class Observation {

    private final ObservationId id;
    private final String seriesName;
    private final ObservationValue value;
    private final ObservationStatus status;
    private final ReportingArea area;
    private final Map<String, String> dimensions;

    public Observation(ObservationId id,
                       String seriesName,
                       ObservationValue value,
                       ObservationStatus status,
                       ReportingArea area,
                       Map<String, String> dimensions) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.value = Objects.requireNonNull(value, "value must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.area = Objects.requireNonNull(area, "area must not be null");
        this.seriesName = seriesName == null ? "" : seriesName.strip();
        this.dimensions = dimensions == null ? Map.of() : Map.copyOf(dimensions);
    }

    public ObservationId id() {
        return id;
    }

    public SeriesKey seriesKey() {
        return id.seriesKey();
    }

    public Period period() {
        return id.period();
    }

    public String seriesName() {
        return seriesName;
    }

    public ObservationValue value() {
        return value;
    }

    public ObservationStatus status() {
        return status;
    }

    public ReportingArea area() {
        return area;
    }

    public Map<String, String> dimensions() {
        return dimensions;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || (other instanceof Observation observation && id.equals(observation.id));
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Observation[" + id + " = " + value.amount() + " " + value.unit().code() + "]";
    }
}
