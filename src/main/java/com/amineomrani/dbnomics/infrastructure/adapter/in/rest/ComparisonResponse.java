package com.amineomrani.dbnomics.infrastructure.adapter.in.rest;

import com.amineomrani.dbnomics.application.model.IngestionComparison;

/**
 * Comparison of the latest sequential and chunk ingestions, as exposed by the REST API.
 */
record ComparisonResponse(IngestionResponse sequential,
                          IngestionResponse chunk,
                          boolean sameInput,
                          double speedUp,
                          double commitReduction) {

    static ComparisonResponse from(IngestionComparison comparison) {
        return new ComparisonResponse(
                IngestionResponse.from(comparison.sequential()),
                IngestionResponse.from(comparison.chunk()),
                comparison.sameInput(),
                comparison.speedUp(),
                comparison.commitReduction());
    }
}
