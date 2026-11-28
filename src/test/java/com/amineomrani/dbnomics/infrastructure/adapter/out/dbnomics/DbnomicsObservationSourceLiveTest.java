package com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics;

import com.amineomrani.dbnomics.application.port.out.DatasetQuery;
import com.amineomrani.dbnomics.application.port.out.SourcePage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Calls the real DBnomics API to check that the adapter still matches its response format.
 * Disabled by default: run it with {@code ./mvnw test -Ddbnomics.live=true -Dtest=DbnomicsObservationSourceLiveTest}.
 */
@EnabledIfSystemProperty(named = "dbnomics.live", matches = "true")
class DbnomicsObservationSourceLiveTest {

    private final DbnomicsObservationSource source = new DbnomicsObservationSource(
            RestClient.builder().baseUrl("https://api.db.nomics.world/v22").build(),
            JsonMapper.builder().build());

    @Test
    void fetches_and_translates_a_real_page() {
        DatasetQuery france = new DatasetQuery("Eurostat", "une_rt_m", Map.of("geo", List.of("FR")));

        SourcePage page = source.fetchPage(france, 0, 5);

        assertThat(page.seriesCount()).isPositive();
        assertThat(page.totalSeries()).isPositive();
        assertThat(page.observations()).isNotEmpty()
                .allSatisfy(observation -> {
                    assertThat(observation.areaCode()).isEqualTo("FR");
                    assertThat(observation.areaLabel()).isEqualTo("France");
                });
    }
}
