package com.amineomrani.dbnomics.infrastructure.adapter.out.persistence;

import com.amineomrani.dbnomics.application.port.out.ObservationRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * Wires the PostgreSQL adapter behind the {@link ObservationRepository} port.
 */
@Configuration(proxyBeanMethods = false)
class PersistenceConfiguration {

    @Bean
    ObservationRepository jdbcObservationRepository(NamedParameterJdbcTemplate jdbc, JsonMapper jsonMapper) {
        return new JdbcObservationRepository(jdbc, jsonMapper);
    }
}
