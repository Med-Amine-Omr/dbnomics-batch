package com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics;

import com.amineomrani.dbnomics.domain.model.Frequency;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import com.amineomrani.dbnomics.domain.model.SeriesKey;
import com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics.DbnomicsSeriesResponse.Dataset;
import com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics.DbnomicsSeriesResponse.Series;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Anti-corruption layer: translates DBnomics series into domain {@link RawObservation}s.
 *
 * <p>Translates the format only — parallel arrays become one observation per period,
 * the {@code "NA"} marker becomes a missing amount, DBnomics frequency names become
 * {@link Frequency} values. Business rules are left to the domain.
 *
 * <p>A series that cannot be translated (unknown frequency, missing area or unit dimension,
 * arrays of different lengths) is skipped with a warning instead of failing the whole page.
 */
class DbnomicsSeriesMapper {

    static final String AREA_DIMENSION = "geo";
    static final String UNIT_DIMENSION = "unit";

    private static final Logger log = LoggerFactory.getLogger(DbnomicsSeriesMapper.class);

    private static final String MISSING_VALUE = "NA";
    private static final String FLAG_ATTRIBUTE = "OBS_FLAG";

    private static final Map<String, Frequency> FREQUENCIES = Map.of(
            "annual", Frequency.ANNUAL,
            "bi-annual", Frequency.SEMI_ANNUAL,
            "quarterly", Frequency.QUARTERLY,
            "monthly", Frequency.MONTHLY,
            "weekly", Frequency.WEEKLY,
            "daily", Frequency.DAILY);

    /** Translates every series of a page; series that cannot be translated are skipped. */
    List<RawObservation> toRawObservations(List<Series> seriesList, Dataset dataset) {
        if (seriesList == null) {
            return List.of();
        }
        List<RawObservation> observations = new ArrayList<>();
        for (Series series : seriesList) {
            observations.addAll(toRawObservations(series, dataset));
        }
        return observations;
    }

    private List<RawObservation> toRawObservations(Series series, Dataset dataset) {
        Optional<Frequency> frequency = frequencyOf(series);
        Map<String, String> dimensions = series.dimensions() == null ? Map.of() : series.dimensions();
        String areaCode = dimensions.get(AREA_DIMENSION);
        String unitCode = dimensions.get(UNIT_DIMENSION);
        List<String> periods = series.period() == null ? List.of() : series.period();
        List<String> values = series.value() == null ? List.of() : series.value();

        if (frequency.isEmpty()) {
            return skip(series, "unsupported frequency '" + series.frequency() + "'");
        }
        if (areaCode == null || unitCode == null) {
            return skip(series, "missing '" + AREA_DIMENSION + "' or '" + UNIT_DIMENSION + "' dimension");
        }
        if (periods.size() != values.size()) {
            return skip(series, periods.size() + " periods but " + values.size() + " values");
        }

        SeriesKey key = new SeriesKey(series.providerCode(), series.datasetCode(), series.seriesCode());
        List<String> flags = flagsOf(series, periods.size());
        String areaLabel = dataset == null ? null : dataset.labelOf(AREA_DIMENSION, areaCode);
        String unitLabel = dataset == null ? null : dataset.labelOf(UNIT_DIMENSION, unitCode);

        List<RawObservation> observations = new ArrayList<>(periods.size());
        for (int i = 0; i < periods.size(); i++) {
            observations.add(new RawObservation(
                    key,
                    series.seriesName(),
                    frequency.get(),
                    periods.get(i),
                    amountOf(values.get(i)),
                    flags.get(i),
                    areaCode,
                    areaLabel,
                    unitCode,
                    unitLabel,
                    dimensions));
        }
        return observations;
    }

    private static Optional<Frequency> frequencyOf(Series series) {
        return Optional.ofNullable(series.frequency()).map(FREQUENCIES::get);
    }

    /** The {@code "NA"} marker and {@code null} both mean that no value was published. */
    private static String amountOf(String value) {
        return (value == null || MISSING_VALUE.equals(value)) ? null : value;
    }

    /**
     * Returns one flag per observation. DBnomics publishes the {@code OBS_FLAG} attribute either as
     * an array (one flag per observation) or as a single string applying to every observation.
     */
    private static List<String> flagsOf(Series series, int size) {
        Object flagValues = attribute(series, FLAG_ATTRIBUTE);
        if (flagValues instanceof List<?> list && list.size() == size) {
            List<String> flags = new ArrayList<>(size);
            list.forEach(flag -> flags.add(emptyToNull(flag)));
            return flags;
        }
        return Collections.nCopies(size, emptyToNull(flagValues instanceof List<?> ? null : flagValues));
    }

    private static Object attribute(Series series, String name) {
        if (series.observationsAttributes() == null) {
            return null;
        }
        Map<Object, Object> attributes = new HashMap<>();
        for (List<Object> attribute : series.observationsAttributes()) {
            if (attribute != null && attribute.size() == 2) {
                attributes.put(attribute.get(0), attribute.get(1));
            }
        }
        return attributes.get(name);
    }

    private static String emptyToNull(Object value) {
        return (value == null || value.toString().isBlank()) ? null : value.toString();
    }

    private static List<RawObservation> skip(Series series, String reason) {
        log.warn("Skipping series {}/{}/{}: {}",
                series.providerCode(), series.datasetCode(), series.seriesCode(), reason);
        return List.of();
    }
}
