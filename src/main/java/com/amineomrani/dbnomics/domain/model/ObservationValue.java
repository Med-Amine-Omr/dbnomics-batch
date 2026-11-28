package com.amineomrani.dbnomics.domain.model;

import com.amineomrani.dbnomics.domain.exception.InvalidObservationValueException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * A measured amount and the unit it is expressed in.
 *
 * <p>The amount is stored as a {@link BigDecimal} with a fixed scale of {@value #SCALE},
 * so that two values representing the same number are equal.
 *
 * @param amount measured amount
 * @param unit   unit of the amount
 */
public record ObservationValue(BigDecimal amount, UnitOfMeasure unit) {

    /** Number of decimal places kept for every amount. */
    public static final int SCALE = 4;

    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1_000);

    public ObservationValue {
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(unit, "unit must not be null");
        amount = amount.setScale(SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Parses an amount as published by a provider, for example {@code "5.5"}.
     *
     * @throws InvalidObservationValueException if the amount is not a number
     */
    public static ObservationValue parse(String rawAmount, UnitOfMeasure unit) {
        Objects.requireNonNull(rawAmount, "rawAmount must not be null");
        try {
            return new ObservationValue(new BigDecimal(rawAmount.strip()), unit);
        } catch (NumberFormatException e) {
            throw new InvalidObservationValueException(rawAmount, e);
        }
    }

    /**
     * Returns this value expressed in a comparable unit: thousands of persons become persons.
     * Values in any other unit are returned unchanged.
     */
    public ObservationValue normalized() {
        if (unit.isSameUnitAs(UnitOfMeasure.THOUSAND_PERSONS)) {
            return new ObservationValue(amount.multiply(THOUSAND), UnitOfMeasure.PERSONS);
        }
        return this;
    }
}
