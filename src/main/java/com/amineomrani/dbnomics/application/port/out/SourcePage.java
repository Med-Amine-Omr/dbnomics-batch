package com.amineomrani.dbnomics.application.port.out;

import com.amineomrani.dbnomics.domain.model.RawObservation;

import java.util.List;

/**
 * Observations of one page of series returned by an {@link ObservationSource}.
 *
 * @param observations observations of the series of this page, in publication order
 * @param offset       index of the first series of this page
 * @param seriesCount  number of series in this page
 * @param totalSeries  number of series matching the query
 */
public record SourcePage(List<RawObservation> observations, int offset, int seriesCount, long totalSeries) {

    public SourcePage {
        if (offset < 0 || seriesCount < 0 || totalSeries < 0) {
            throw new IllegalArgumentException("offset, seriesCount and totalSeries must not be negative");
        }
        observations = observations == null ? List.of() : List.copyOf(observations);
    }

    /** Offset of the next page. */
    public int nextOffset() {
        return offset + seriesCount;
    }

    /** Whether no page follows this one. An empty page is always the last one. */
    public boolean isLast() {
        return seriesCount == 0 || nextOffset() >= totalSeries;
    }
}
