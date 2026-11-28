package com.amineomrani.dbnomics.domain.model;

import java.util.Objects;

/**
 * Identity of an observation: there is at most one observation per series and period.
 *
 * @param seriesKey series the observation belongs to
 * @param period    period the observation covers
 */
public record ObservationId(SeriesKey seriesKey, Period period) {

    public ObservationId {
        Objects.requireNonNull(seriesKey, "seriesKey must not be null");
        Objects.requireNonNull(period, "period must not be null");
    }

    @Override
    public String toString() {
        return seriesKey + "@" + period.code();
    }
}
