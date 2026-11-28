package com.amineomrani.dbnomics.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class UnitOfMeasureTest {

    @Test
    void uses_the_code_as_label_when_none_is_given() {
        assertThat(new UnitOfMeasure("PC_ACT", null).label()).isEqualTo("PC_ACT");
        assertThat(new UnitOfMeasure("PC_ACT", " ").label()).isEqualTo("PC_ACT");
    }

    @Test
    void compares_units_by_code_only() {
        assertThat(new UnitOfMeasure("THS_PER", "Thousands of people").isSameUnitAs(UnitOfMeasure.THOUSAND_PERSONS)).isTrue();
        assertThat(new UnitOfMeasure("PC_ACT", null).isSameUnitAs(UnitOfMeasure.THOUSAND_PERSONS)).isFalse();
    }

    @Test
    void rejects_a_blank_code() {
        assertThatIllegalArgumentException().isThrownBy(() -> new UnitOfMeasure(" ", "label"));
    }
}
