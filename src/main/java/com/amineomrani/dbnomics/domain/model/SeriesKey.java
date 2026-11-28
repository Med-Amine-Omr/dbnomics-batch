package com.amineomrani.dbnomics.domain.model;

import java.util.Objects;

/**
 * Identifies a time series: the provider publishing it, the dataset it belongs to
 * and its code within that dataset.
 *
 * @param providerCode provider code, for example {@code Eurostat}
 * @param datasetCode  dataset code, for example {@code une_rt_m}
 * @param seriesCode   series code, for example {@code M.NSA.TOTAL.PC_ACT.F.AT}
 */
public record SeriesKey(String providerCode, String datasetCode, String seriesCode) {

    public SeriesKey {
        providerCode = requireNonBlank(providerCode, "providerCode");
        datasetCode = requireNonBlank(datasetCode, "datasetCode");
        seriesCode = requireNonBlank(seriesCode, "seriesCode");
    }

    /** Returns the key in the DBnomics notation: {@code provider/dataset/series}. */
    @Override
    public String toString() {
        return providerCode + "/" + datasetCode + "/" + seriesCode;
    }

    private static String requireNonBlank(String value, String name) {
        Objects.requireNonNull(value, name + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.strip();
    }
}
