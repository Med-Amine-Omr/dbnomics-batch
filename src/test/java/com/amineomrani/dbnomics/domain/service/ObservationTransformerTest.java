package com.amineomrani.dbnomics.domain.service;

import com.amineomrani.dbnomics.domain.model.Frequency;
import com.amineomrani.dbnomics.domain.model.Observation;
import com.amineomrani.dbnomics.domain.model.ObservationStatus;
import com.amineomrani.dbnomics.domain.model.Period;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import com.amineomrani.dbnomics.domain.model.RejectionReason;
import com.amineomrani.dbnomics.domain.model.ReportingArea.AreaType;
import com.amineomrani.dbnomics.domain.model.SeriesKey;
import com.amineomrani.dbnomics.domain.model.TransformationResult;
import com.amineomrani.dbnomics.domain.model.TransformationResult.Accepted;
import com.amineomrani.dbnomics.domain.model.TransformationResult.Rejected;
import com.amineomrani.dbnomics.domain.model.UnitOfMeasure;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ObservationTransformerTest {

    private static final SeriesKey SERIES = new SeriesKey("Eurostat", "une_rt_m", "M.NSA.TOTAL.PC_ACT.F.EL");

    private final ObservationTransformer transformer = new ObservationTransformer();

    @Test
    void accepts_a_valid_observation_and_applies_every_rule() {
        RawObservation raw = raw("2024-03", "5.5", "p", "EL", "Greece", "PC_ACT", "Percentage of population in the labour force");

        Observation observation = accepted(transformer.transform(raw));

        assertThat(observation.seriesKey()).isEqualTo(SERIES);
        assertThat(observation.period()).isEqualTo(new Period("2024-03", Frequency.MONTHLY));
        assertThat(observation.value().amount()).isEqualTo(new BigDecimal("5.5000"));
        assertThat(observation.value().unit().code()).isEqualTo("PC_ACT");
        assertThat(observation.status()).isEqualTo(ObservationStatus.PROVISIONAL);
        assertThat(observation.area().type()).isEqualTo(AreaType.COUNTRY);
        assertThat(observation.area().iso()).contains("GR");
        assertThat(observation.area().label()).isEqualTo("Greece");
        assertThat(observation.dimensions()).containsEntry("sex", "F");
    }

    @Test
    void normalizes_thousands_of_persons_to_persons() {
        RawObservation raw = raw("2024-03", "12.5", null, "FR", "France", "THS_PER", "Thousand persons");

        Observation observation = accepted(transformer.transform(raw));

        assertThat(observation.value().amount()).isEqualTo(new BigDecimal("12500.0000"));
        assertThat(observation.value().unit()).isEqualTo(UnitOfMeasure.PERSONS);
        assertThat(observation.status()).isEqualTo(ObservationStatus.NORMAL);
    }

    @Test
    void classifies_an_aggregate_area() {
        RawObservation raw = raw("2024-03", "6.1", null, "EU27_2020", "European Union - 27 countries (from 2020)", "PC_ACT", null);

        Observation observation = accepted(transformer.transform(raw));

        assertThat(observation.area().type()).isEqualTo(AreaType.AGGREGATE);
        assertThat(observation.area().iso()).isEmpty();
    }

    @Test
    void rejects_an_observation_without_value() {
        RawObservation raw = raw("2024-03", null, null, "AT", "Austria", "PC_ACT", null);

        Rejected rejected = rejected(transformer.transform(raw));

        assertThat(rejected.reason()).isEqualTo(RejectionReason.MISSING_VALUE);
        assertThat(rejected.source()).isSameAs(raw);
        assertThat(rejected.detail()).contains("2024-03");
    }

    @Test
    void rejects_an_observation_whose_period_does_not_match_the_frequency() {
        RawObservation raw = raw("2024-Q1", "5.5", null, "AT", "Austria", "PC_ACT", null);

        Rejected rejected = rejected(transformer.transform(raw));

        assertThat(rejected.reason()).isEqualTo(RejectionReason.INVALID_PERIOD);
        assertThat(rejected.detail()).contains("2024-Q1", "MONTHLY");
    }

    @Test
    void rejects_an_observation_whose_value_is_not_a_number() {
        RawObservation raw = raw("2024-03", "n/a", null, "AT", "Austria", "PC_ACT", null);

        Rejected rejected = rejected(transformer.transform(raw));

        assertThat(rejected.reason()).isEqualTo(RejectionReason.INVALID_VALUE);
        assertThat(rejected.detail()).contains("n/a");
    }

    @Test
    void reports_a_missing_value_before_checking_the_period() {
        RawObservation raw = raw("not-a-period", null, null, "AT", "Austria", "PC_ACT", null);

        assertThat(rejected(transformer.transform(raw)).reason()).isEqualTo(RejectionReason.MISSING_VALUE);
    }

    private static RawObservation raw(String periodCode, String rawAmount, String flag,
                                      String areaCode, String areaLabel, String unitCode, String unitLabel) {
        return new RawObservation(SERIES, "Unemployment rate - Females", Frequency.MONTHLY, periodCode,
                rawAmount, flag, areaCode, areaLabel, unitCode, unitLabel, Map.of("sex", "F", "geo", areaCode));
    }

    private static Observation accepted(TransformationResult result) {
        assertThat(result).isInstanceOf(Accepted.class);
        return ((Accepted) result).observation();
    }

    private static Rejected rejected(TransformationResult result) {
        assertThat(result).isInstanceOf(Rejected.class);
        return (Rejected) result;
    }
}
