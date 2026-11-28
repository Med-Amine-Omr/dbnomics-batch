package com.amineomrani.dbnomics.infrastructure.batch;

import com.amineomrani.dbnomics.application.port.out.DatasetQuery;
import com.amineomrani.dbnomics.application.port.out.ObservationSource;
import com.amineomrani.dbnomics.application.port.out.SourcePage;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import org.springframework.batch.infrastructure.item.ExecutionContext;
import org.springframework.batch.infrastructure.item.ItemStreamReader;

import java.util.Objects;

/**
 * Reads raw observations one at a time from an {@link ObservationSource}, fetching pages of series on demand.
 *
 * <p>Only one page is held in memory at a time, whatever the size of the dataset.
 *
 * <p>Restartable: the position (offset of the current page and index in that page) is saved in the
 * step execution context at every commit. A restarted step fetches the same page again and resumes
 * after the last item that was read.
 *
 * <p>Stateful, hence not thread-safe: declare it step-scoped so that every step execution gets its own instance.
 */
public class RawObservationReader implements ItemStreamReader<RawObservation> {

    static final String PAGE_OFFSET_KEY = "rawObservationReader.pageOffset";
    static final String INDEX_IN_PAGE_KEY = "rawObservationReader.indexInPage";

    private final ObservationSource source;
    private final DatasetQuery query;
    private final int pageSize;

    private int pageOffset;
    private int indexInPage;
    private SourcePage currentPage;

    RawObservationReader(ObservationSource source, DatasetQuery query, int pageSize) {
        this.source = Objects.requireNonNull(source, "source must not be null");
        this.query = Objects.requireNonNull(query, "query must not be null");
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be >= 1");
        }
        this.pageSize = pageSize;
    }

    /**
     * Returns the next raw observation, or {@code null} once every page has been read.
     */
    @Override
    public RawObservation read() {
        while (true) {
            if (currentPage == null) {
                currentPage = source.fetchPage(query, pageOffset, pageSize);
            }
            if (indexInPage < currentPage.observations().size()) {
                return currentPage.observations().get(indexInPage++);
            }
            if (currentPage.isLast()) {
                return null;
            }
            pageOffset = currentPage.nextOffset();
            indexInPage = 0;
            currentPage = null;
        }
    }

    /** Restores the position saved by a previous execution, or starts from the beginning. */
    @Override
    public void open(ExecutionContext executionContext) {
        pageOffset = executionContext.getInt(PAGE_OFFSET_KEY, 0);
        indexInPage = executionContext.getInt(INDEX_IN_PAGE_KEY, 0);
        currentPage = null;
    }

    /** Saves the current position; called by Spring Batch before every commit. */
    @Override
    public void update(ExecutionContext executionContext) {
        executionContext.putInt(PAGE_OFFSET_KEY, pageOffset);
        executionContext.putInt(INDEX_IN_PAGE_KEY, indexInPage);
    }

    @Override
    public void close() {
        currentPage = null;
    }
}
