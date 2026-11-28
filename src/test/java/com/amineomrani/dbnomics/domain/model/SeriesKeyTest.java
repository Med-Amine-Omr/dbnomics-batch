package com.amineomrani.dbnomics.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class SeriesKeyTest {

    @Test
    void is_written_in_the_dbnomics_notation() {
        SeriesKey key = new SeriesKey("Eurostat", "une_rt_m", "M.NSA.TOTAL.PC_ACT.F.AT");

        assertThat(key).hasToString("Eurostat/une_rt_m/M.NSA.TOTAL.PC_ACT.F.AT");
    }

    @Test
    void keys_with_the_same_codes_are_equal() {
        assertThat(new SeriesKey("Eurostat", "une_rt_m", "M.NSA.TOTAL.PC_ACT.F.AT"))
                .isEqualTo(new SeriesKey(" Eurostat ", "une_rt_m", "M.NSA.TOTAL.PC_ACT.F.AT"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void rejects_blank_codes(String blank) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new SeriesKey(blank, "une_rt_m", "M.NSA.TOTAL.PC_ACT.F.AT"))
                .withMessage("providerCode must not be blank");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new SeriesKey("Eurostat", blank, "M.NSA.TOTAL.PC_ACT.F.AT"))
                .withMessage("datasetCode must not be blank");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new SeriesKey("Eurostat", "une_rt_m", blank))
                .withMessage("seriesCode must not be blank");
    }

    @Test
    void rejects_missing_codes() {
        assertThatNullPointerException()
                .isThrownBy(() -> new SeriesKey(null, "une_rt_m", "M.NSA.TOTAL.PC_ACT.F.AT"))
                .withMessage("providerCode must not be null");
    }
}
