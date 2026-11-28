package com.amineomrani.dbnomics.application.port.out;

/**
 * Outbound port: provides the raw observations of a dataset, page by page.
 *
 * <p>Pages are made of series: a page holds every observation of {@code pageSize} series.
 * Implementations translate the provider format into {@link com.amineomrani.dbnomics.domain.model.RawObservation}s.
 */
public interface ObservationSource {

    /**
     * Fetches the observations of the series {@code offset} to {@code offset + pageSize - 1}.
     *
     * @param query    series to select
     * @param offset   index of the first series to fetch, starting at 0
     * @param pageSize maximum number of series to fetch
     */
    SourcePage fetchPage(DatasetQuery query, int offset, int pageSize);
}
