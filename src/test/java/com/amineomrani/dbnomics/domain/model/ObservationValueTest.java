package com.amineomrani.dbnomics.domain.model;

import com.amineomrani.dbnomics.domain.exception.InvalidObservationValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ObservationValueTest {

    private static final UnitOfMeasure PERCENTAGE = new UnitOfMeasure("PC_ACT", "Percentage of population in the labour force");

    @Test
    void parses_a_published_amount_with_a_fixed_scale() {
        ObservationValue value = ObservationValue.parse("5.5", PERCENTAGE);

        assertThat(value.amount()).isEqualTo(new BigDecimal("5.5000"));
        assertThat(value.unit()).isEqualTo(PERCENTAGE);
    }

    @Test
    void rounds_half_up_beyond_the_scale() {
        assertThat(ObservationValue.parse("1.23455", PERCENTAGE).amount()).isEqualTo(new BigDecimal("1.2346"));
        assertThat(ObservationValue.parse("1.23454", PERCENTAGE).amount()).isEqualTo(new BigDecimal("1.2345"));
    }

    @Test
    void values_of_the_same_number_are_equal_whatever_their_written_precision() {
        assertThat(ObservationValue.parse("5.5", PERCENTAGE))
                .isEqualTo(ObservationValue.parse("5.50", PERCENTAGE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"NA", "abc", "", "5,5"})
    void rejects_an_amount_that_is_not_a_number(String rawAmount) {
        assertThatThrownBy(() -> ObservationValue.parse(rawAmount, PERCENTAGE))
                .isInstanceOf(InvalidObservationValueException.class)
                .hasMessageContaining(rawAmount);
    }

    @Test
    void normalizes_thousands_of_persons_to_persons() {
        ObservationValue thousands = ObservationValue.parse("12.5", UnitOfMeasure.THOUSAND_PERSONS);

        ObservationValue normalized = thousands.normalized();

        assertThat(normalized.amount()).isEqualTo(new BigDecimal("12500.0000"));
        assertThat(normalized.unit()).isEqualTo(UnitOfMeasure.PERSONS);
    }

    @Test
    void recognizes_thousands_of_persons_whatever_the_published_label() {
        UnitOfMeasure published = new UnitOfMeasure("THS_PER", "Thousands of people");

        assertThat(ObservationValue.parse("1", published).normalized().unit()).isEqualTo(UnitOfMeasure.PERSONS);
    }

    @Test
    void leaves_other_units_unchanged() {
        ObservationValue percentage = ObservationValue.parse("5.5", PERCENTAGE);

        assertThat(percentage.normalized()).isSameAs(percentage);
    }
}
