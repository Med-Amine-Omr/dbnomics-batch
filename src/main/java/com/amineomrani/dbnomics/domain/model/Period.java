package com.amineomrani.dbnomics.domain.model;

import com.amineomrani.dbnomics.domain.exception.InvalidPeriodException;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A period of a time series, such as {@code 2024-03} for a monthly series.
 *
 * <p>Value object: immutable, compared by value, and always valid. A period can only be
 * created if its code matches its frequency and denotes a real calendar period.
 *
 * @param code      period code as published by the provider, for example {@code 2024-Q1}
 * @param frequency frequency the code is expressed in
 */
public record Period(String code, Frequency frequency) {

    /**
     * @throws InvalidPeriodException if the code is blank, does not match the frequency,
     *                                or does not denote a real calendar period
     */
    public Period {
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(frequency, "frequency must not be null");
        code = code.strip();
        frequency.startDateOf(code);
    }

    /** First day covered by the period. */
    public LocalDate startDate() {
        return frequency.startDateOf(code);
    }

    /** Last day covered by the period, inclusive. */
    public LocalDate endDate() {
        return frequency.endDate(startDate());
    }
}
