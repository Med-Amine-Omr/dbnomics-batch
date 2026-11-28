package com.amineomrani.dbnomics.domain.model;

import com.amineomrani.dbnomics.domain.model.ReportingArea.AreaType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ReportingAreaTest {

    @ParameterizedTest(name = "{0} is the country with ISO code {1}")
    @CsvSource({
            "AT, AT",
            "FR, FR",
            "EL, GR",
            "UK, GB"
    })
    void recognizes_a_country_and_its_iso_code(String code, String expectedIsoCode) {
        ReportingArea area = ReportingArea.of(code, "label");

        assertThat(area.type()).isEqualTo(AreaType.COUNTRY);
        assertThat(area.iso()).contains(expectedIsoCode);
    }

    @ParameterizedTest
    @ValueSource(strings = {"EU27_2020", "EA20", "EA21"})
    void recognizes_an_aggregate_which_has_no_iso_code(String code) {
        ReportingArea area = ReportingArea.of(code, "label");

        assertThat(area.type()).isEqualTo(AreaType.AGGREGATE);
        assertThat(area.iso()).isEmpty();
    }

    @Test
    void keeps_the_label_published_by_the_provider() {
        assertThat(ReportingArea.of("EL", "Greece").label()).isEqualTo("Greece");
        assertThat(ReportingArea.of("EL", null).label()).isEqualTo("EL");
    }

    @Test
    void cannot_be_built_in_an_inconsistent_state() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ReportingArea("FR", "France", AreaType.COUNTRY, null));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ReportingArea("EA20", "Euro area", AreaType.AGGREGATE, "EA"));
    }
}
