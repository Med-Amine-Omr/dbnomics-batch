package com.amineomrani.dbnomics.domain.model;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The geopolitical entity an observation is reported for: a country, or an aggregate
 * of countries such as the European Union or the euro area.
 *
 * @param code    code as published by the provider, for example {@code EL} or {@code EU27_2020}
 * @param label   human-readable label; defaults to the code when the provider gives none
 * @param type    whether the area is a country or an aggregate
 * @param isoCode ISO 3166-1 alpha-2 code of a country, {@code null} for an aggregate
 */
public record ReportingArea(String code, String label, AreaType type, String isoCode) {

    /** Kind of reporting area. */
    public enum AreaType { COUNTRY, AGGREGATE }

    private static final Pattern COUNTRY_CODE = Pattern.compile("[A-Z]{2}");

    /** Eurostat country codes that differ from ISO 3166-1. */
    private static final Map<String, String> EUROSTAT_TO_ISO = Map.of(
            "EL", "GR",
            "UK", "GB");

    public ReportingArea {
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(type, "type must not be null");
        if (code.isBlank()) {
            throw new IllegalArgumentException("code must not be blank");
        }
        code = code.strip();
        label = (label == null || label.isBlank()) ? code : label.strip();
        if (type == AreaType.COUNTRY && isoCode == null) {
            throw new IllegalArgumentException("a country must have an ISO code");
        }
        if (type == AreaType.AGGREGATE && isoCode != null) {
            throw new IllegalArgumentException("an aggregate has no ISO code");
        }
    }

    /**
     * Creates an area from a provider code: two-letter codes are countries,
     * any other code is an aggregate. Eurostat country codes are mapped to ISO codes.
     */
    public static ReportingArea of(String code, String label) {
        Objects.requireNonNull(code, "code must not be null");
        String normalizedCode = code.strip();
        if (COUNTRY_CODE.matcher(normalizedCode).matches()) {
            String isoCode = EUROSTAT_TO_ISO.getOrDefault(normalizedCode, normalizedCode);
            return new ReportingArea(normalizedCode, label, AreaType.COUNTRY, isoCode);
        }
        return new ReportingArea(normalizedCode, label, AreaType.AGGREGATE, null);
    }

    /** ISO 3166-1 alpha-2 code, present for countries only. */
    public Optional<String> iso() {
        return Optional.ofNullable(isoCode);
    }
}
