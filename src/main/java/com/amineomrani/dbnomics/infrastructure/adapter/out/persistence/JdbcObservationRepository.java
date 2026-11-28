package com.amineomrani.dbnomics.infrastructure.adapter.out.persistence;

import com.amineomrani.dbnomics.application.port.out.ObservationRepository;
import com.amineomrani.dbnomics.domain.model.Observation;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import tools.jackson.databind.json.JsonMapper;

import java.sql.Types;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;

/**
 * {@link ObservationRepository} backed by PostgreSQL through plain JDBC.
 *
 * <p>Every write is an upsert on the {@code (provider, dataset, series, period)} unique constraint:
 * storing an observation that already exists replaces its attributes, so ingestion is idempotent.
 *
 * <p>The repository does not open transactions: the caller (a Spring Batch step) decides the
 * transaction boundaries, which is precisely what differs between sequential and chunk processing.
 */
class JdbcObservationRepository implements ObservationRepository {

    static final String UPSERT_SQL = """
            INSERT INTO observation (provider_code, dataset_code, series_code, period_code,
                                     series_name, frequency, period_start, period_end,
                                     amount, unit_code, unit_label, status,
                                     area_code, area_label, area_type, area_iso_code, dimensions)
            VALUES (:providerCode, :datasetCode, :seriesCode, :periodCode,
                    :seriesName, :frequency, :periodStart, :periodEnd,
                    :amount, :unitCode, :unitLabel, :status,
                    :areaCode, :areaLabel, :areaType, :areaIsoCode, CAST(:dimensions AS JSONB))
            ON CONFLICT ON CONSTRAINT uk_observation_series_period DO UPDATE SET
                series_name   = EXCLUDED.series_name,
                frequency     = EXCLUDED.frequency,
                period_start  = EXCLUDED.period_start,
                period_end    = EXCLUDED.period_end,
                amount        = EXCLUDED.amount,
                unit_code     = EXCLUDED.unit_code,
                unit_label    = EXCLUDED.unit_label,
                status        = EXCLUDED.status,
                area_code     = EXCLUDED.area_code,
                area_label    = EXCLUDED.area_label,
                area_type     = EXCLUDED.area_type,
                area_iso_code = EXCLUDED.area_iso_code,
                dimensions    = EXCLUDED.dimensions,
                updated_at    = now()
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final JsonMapper jsonMapper;

    JdbcObservationRepository(NamedParameterJdbcTemplate jdbc, JsonMapper jsonMapper) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc must not be null");
        this.jsonMapper = Objects.requireNonNull(jsonMapper, "jsonMapper must not be null");
    }

    /** One statement, one round trip to the database. */
    @Override
    public void save(Observation observation) {
        Objects.requireNonNull(observation, "observation must not be null");
        jdbc.update(UPSERT_SQL, parametersOf(observation));
    }

    /** One JDBC batch: all statements are sent to the database in a single round trip. */
    @Override
    public void saveAll(List<Observation> observations) {
        Objects.requireNonNull(observations, "observations must not be null");
        if (observations.isEmpty()) {
            return;
        }
        SqlParameterSource[] batch = observations.stream()
                .map(this::parametersOf)
                .toArray(SqlParameterSource[]::new);
        jdbc.batchUpdate(UPSERT_SQL, batch);
    }

    private SqlParameterSource parametersOf(Observation observation) {
        return new MapSqlParameterSource()
                .addValue("providerCode", observation.seriesKey().providerCode())
                .addValue("datasetCode", observation.seriesKey().datasetCode())
                .addValue("seriesCode", observation.seriesKey().seriesCode())
                .addValue("periodCode", observation.period().code())
                .addValue("seriesName", observation.seriesName())
                .addValue("frequency", observation.period().frequency().name())
                .addValue("periodStart", observation.period().startDate())
                .addValue("periodEnd", observation.period().endDate())
                .addValue("amount", observation.value().amount())
                .addValue("unitCode", observation.value().unit().code())
                .addValue("unitLabel", observation.value().unit().label())
                .addValue("status", observation.status().name())
                .addValue("areaCode", observation.area().code())
                .addValue("areaLabel", observation.area().label())
                .addValue("areaType", observation.area().type().name())
                .addValue("areaIsoCode", observation.area().isoCode(), Types.CHAR)
                .addValue("dimensions", jsonMapper.writeValueAsString(new TreeMap<>(observation.dimensions())));
    }
}
