package com.amineomrani.dbnomics.domain.model;

import java.util.Map;
import java.util.Objects;

/**
 * One observation as published by a statistical provider, before any business rule is applied.
 *
 * <p>Provider-specific formats (JSON structure, column arrays, missing-value markers) are
 * already translated by the source adapter. Fields the business rules validate or transform
 * are kept as published: the period code, the amount and the observation flag.
 *
 * @param seriesKey   series the observation belongs to
 * @param seriesName  human-readable name of the series
 * @param frequency   frequency of the series
 * @param periodCode  period code as published, for example {@code 2024-03}
 * @param rawAmount   amount as published, or {@code null} when the provider reports no value
 * @param flag        observation flag as published, or {@code null} when there is none
 * @param areaCode    code of the reporting area, for example {@code AT}
 * @param areaLabel   label of the reporting area, may be {@code null}
 * @param unitCode    code of the unit of measure, for example {@code PC_ACT}
 * @param unitLabel   label of the unit of measure, may be {@code null}
 * @param dimensions  all dimension codes of the series, for example {@code sex=F}
 */
public record RawObservation(
        SeriesKey seriesKey,
        String seriesName,
        Frequency frequency,
        String periodCode,
        String rawAmount,
        String flag,
        String areaCode,
        String areaLabel,
        String unitCode,
        String unitLabel,
        Map<String, String> dimensions) {

    public RawObservation {
        Objects.requireNonNull(seriesKey, "seriesKey must not be null");
        Objects.requireNonNull(frequency, "frequency must not be null");
        Objects.requireNonNull(periodCode, "periodCode must not be null");
        Objects.requireNonNull(areaCode, "areaCode must not be null");
        Objects.requireNonNull(unitCode, "unitCode must not be null");
        dimensions = dimensions == null ? Map.of() : Map.copyOf(dimensions);
    }

    /** Whether the provider reported a value for this observation. */
    public boolean hasAmount() {
        return rawAmount != null && !rawAmount.isBlank();
    }
}
