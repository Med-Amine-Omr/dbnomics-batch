package com.amineomrani.dbnomics.domain.model;

import com.amineomrani.dbnomics.domain.exception.InvalidPeriodException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeriodTest {

    @ParameterizedTest(name = "{0} {1} covers {2} to {3}")
    @CsvSource({
            "ANNUAL,      2024,       2024-01-01, 2024-12-31",
            "SEMI_ANNUAL, 2024-S1,    2024-01-01, 2024-06-30",
            "SEMI_ANNUAL, 2024-S2,    2024-07-01, 2024-12-31",
            "QUARTERLY,   2024-Q1,    2024-01-01, 2024-03-31",
            "QUARTERLY,   2024-Q4,    2024-10-01, 2024-12-31",
            "MONTHLY,     2024-02,    2024-02-01, 2024-02-29",
            "MONTHLY,     2023-02,    2023-02-01, 2023-02-28",
            "MONTHLY,     2025-11,    2025-11-01, 2025-11-30",
            "WEEKLY,      2024-W01,   2024-01-01, 2024-01-07",
            "WEEKLY,      2020-W53,   2020-12-28, 2021-01-03",
            "DAILY,       2024-03-15, 2024-03-15, 2024-03-15"
    })
    void computes_the_dates_covered_by_a_valid_period(Frequency frequency, String code,
                                                      LocalDate expectedStart, LocalDate expectedEnd) {
        Period period = new Period(code, frequency);

        assertThat(period.startDate()).isEqualTo(expectedStart);
        assertThat(period.endDate()).isEqualTo(expectedEnd);
    }

    @ParameterizedTest(name = "{1} is not a valid {0} period")
    @CsvSource({
            "MONTHLY,     2024-13",
            "MONTHLY,     2024-1",
            "MONTHLY,     2024",
            "QUARTERLY,   2024-Q5",
            "SEMI_ANNUAL, 2024-S3",
            "ANNUAL,      24",
            "WEEKLY,      2023-W53",
            "DAILY,       2024-02-30",
            "DAILY,       2024-03",
            "MONTHLY,     ''"
    })
    void rejects_a_code_that_does_not_denote_a_real_period(Frequency frequency, String code) {
        assertThatThrownBy(() -> new Period(code, frequency))
                .isInstanceOf(InvalidPeriodException.class)
                .hasMessageContaining(frequency.name());
    }

    @Test
    void strips_surrounding_whitespace_from_the_code() {
        Period period = new Period(" 2024-03 ", Frequency.MONTHLY);

        assertThat(period.code()).isEqualTo("2024-03");
    }

    @Test
    void periods_with_the_same_code_and_frequency_are_equal() {
        assertThat(new Period("2024-03", Frequency.MONTHLY))
                .isEqualTo(new Period("2024-03", Frequency.MONTHLY))
                .hasSameHashCodeAs(new Period("2024-03", Frequency.MONTHLY));
    }

    @Test
    void rejects_missing_code_or_frequency() {
        assertThatNullPointerException().isThrownBy(() -> new Period(null, Frequency.MONTHLY));
        assertThatNullPointerException().isThrownBy(() -> new Period("2024-03", null));
    }
}
