package com.amineomrani.dbnomics.domain.model;

import java.util.Objects;

/**
 * Unit in which the values of a series are expressed.
 *
 * @param code  unit code, for example {@code PC_ACT}
 * @param label human-readable label; defaults to the code when the provider gives none
 */
public record UnitOfMeasure(String code, String label) {

    /** Thousands of persons, as published by Eurostat. */
    public static final UnitOfMeasure THOUSAND_PERSONS = new UnitOfMeasure("THS_PER", "Thousand persons");

    /** Persons: the unit thousands of persons are normalized to. */
    public static final UnitOfMeasure PERSONS = new UnitOfMeasure("PER", "Persons");

    public UnitOfMeasure {
        Objects.requireNonNull(code, "code must not be null");
        if (code.isBlank()) {
            throw new IllegalArgumentException("code must not be blank");
        }
        code = code.strip();
        label = (label == null || label.isBlank()) ? code : label.strip();
    }

    /** Two units are the same when their codes are equal, whatever their labels. */
    public boolean isSameUnitAs(UnitOfMeasure other) {
        return code.equals(other.code);
    }
}
