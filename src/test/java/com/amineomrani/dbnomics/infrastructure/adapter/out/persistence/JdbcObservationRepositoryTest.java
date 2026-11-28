package com.amineomrani.dbnomics.infrastructure.adapter.out.persistence;

import com.amineomrani.dbnomics.TestcontainersConfiguration;
import com.amineomrani.dbnomics.application.port.out.ObservationRepository;
import com.amineomrani.dbnomics.domain.model.Frequency;
import com.amineomrani.dbnomics.domain.model.Observation;
import com.amineomrani.dbnomics.domain.model.ObservationId;
import com.amineomrani.dbnomics.domain.model.ObservationStatus;
import com.amineomrani.dbnomics.domain.model.ObservationValue;
import com.amineomrani.dbnomics.domain.model.Period;
import com.amineomrani.dbnomics.domain.model.ReportingArea;
import com.amineomrani.dbnomics.domain.model.SeriesKey;
import com.amineomrani.dbnomics.domain.model.UnitOfMeasure;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JdbcObservationRepositoryTest {

    private static final SeriesKey AUSTRIA_FEMALES = new SeriesKey("Eurostat", "une_rt_m", "M.NSA.TOTAL.PC_ACT.F.AT");
    private static final UnitOfMeasure PERCENTAGE = new UnitOfMeasure("PC_ACT", "Percentage of population in the labour force");

    @Autowired
    private ObservationRepository repository;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void emptyTable() {
        jdbc.sql("TRUNCATE TABLE observation").update();
    }

    @Test
    void is_the_jdbc_implementation_of_the_port() {
        assertThat(repository).isInstanceOf(JdbcObservationRepository.class);
    }

    @Test
    void stores_every_attribute_of_an_observation() {
        repository.save(observation("2024-03", "5.5", ObservationStatus.PROVISIONAL));

        Map<String, Object> row = jdbc.sql("SELECT * FROM observation").query().singleRow();

        assertThat(row)
                .containsEntry("provider_code", "Eurostat")
                .containsEntry("dataset_code", "une_rt_m")
                .containsEntry("series_code", "M.NSA.TOTAL.PC_ACT.F.AT")
                .containsEntry("period_code", "2024-03")
                .containsEntry("series_name", "Unemployment rate - Females - Austria")
                .containsEntry("frequency", "MONTHLY")
                .containsEntry("period_start", Date.valueOf(LocalDate.of(2024, 3, 1)))
                .containsEntry("period_end", Date.valueOf(LocalDate.of(2024, 3, 31)))
                .containsEntry("amount", new BigDecimal("5.5000"))
                .containsEntry("unit_code", "PC_ACT")
                .containsEntry("status", "PROVISIONAL")
                .containsEntry("area_code", "AT")
                .containsEntry("area_label", "Austria")
                .containsEntry("area_type", "COUNTRY")
                .containsEntry("area_iso_code", "AT");
        assertThat(jdbc.sql("SELECT dimensions ->> 'sex' FROM observation").query(String.class).single())
                .isEqualTo("F");
    }

    @Test
    void stores_an_aggregate_area_without_iso_code() {
        Observation euroArea = new Observation(
                new ObservationId(new SeriesKey("Eurostat", "une_rt_m", "M.SA.TOTAL.PC_ACT.T.EA20"),
                        new Period("2024-03", Frequency.MONTHLY)),
                "Unemployment rate - Euro area",
                ObservationValue.parse("6.5", PERCENTAGE),
                ObservationStatus.NORMAL,
                ReportingArea.of("EA20", "Euro area – 20 countries (2023-2025)"),
                Map.of());

        repository.save(euroArea);

        Map<String, Object> row = jdbc.sql("SELECT area_type, area_iso_code, area_label FROM observation").query().singleRow();
        assertThat(row.get("area_type")).isEqualTo("AGGREGATE");
        assertThat(row.get("area_iso_code")).isNull();
        assertThat(row.get("area_label")).isEqualTo("Euro area – 20 countries (2023-2025)");
    }

    @Test
    void replaces_an_observation_that_already_exists() {
        repository.save(observation("2024-03", "5.5", ObservationStatus.PROVISIONAL));
        OffsetDateTime createdAt = timestamp("created_at");

        repository.save(observation("2024-03", "5.7", ObservationStatus.REVISED));

        Map<String, Object> row = jdbc.sql("SELECT amount, status FROM observation").query().singleRow();
        assertThat(row.get("amount")).isEqualTo(new BigDecimal("5.7000"));
        assertThat(row.get("status")).isEqualTo("REVISED");
        assertThat(timestamp("created_at")).isEqualTo(createdAt);
        assertThat(timestamp("updated_at")).isAfterOrEqualTo(createdAt);
    }

    @Test
    void stores_a_batch_of_observations() {
        repository.saveAll(List.of(
                observation("2024-01", "5.1", ObservationStatus.NORMAL),
                observation("2024-02", "5.2", ObservationStatus.NORMAL),
                observation("2024-03", "5.3", ObservationStatus.NORMAL)));

        assertThat(count()).isEqualTo(3);
    }

    @Test
    void storing_the_same_batch_twice_does_not_create_duplicates() {
        List<Observation> batch = List.of(
                observation("2024-01", "5.1", ObservationStatus.NORMAL),
                observation("2024-02", "5.2", ObservationStatus.NORMAL));

        repository.saveAll(batch);
        repository.saveAll(batch);

        assertThat(count()).isEqualTo(2);
    }

    @Test
    void ignores_an_empty_batch() {
        repository.saveAll(List.of());

        assertThat(count()).isZero();
    }

    private long count() {
        return jdbc.sql("SELECT count(*) FROM observation").query(Long.class).single();
    }

    private OffsetDateTime timestamp(String column) {
        return jdbc.sql("SELECT " + column + " FROM observation").query(OffsetDateTime.class).single();
    }

    private static Observation observation(String periodCode, String amount, ObservationStatus status) {
        return new Observation(
                new ObservationId(AUSTRIA_FEMALES, new Period(periodCode, Frequency.MONTHLY)),
                "Unemployment rate - Females - Austria",
                ObservationValue.parse(amount, PERCENTAGE),
                status,
                ReportingArea.of("AT", "Austria"),
                Map.of("sex", "F", "geo", "AT"));
    }
}
