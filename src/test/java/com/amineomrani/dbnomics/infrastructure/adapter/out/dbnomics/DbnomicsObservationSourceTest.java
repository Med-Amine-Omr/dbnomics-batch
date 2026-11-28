package com.amineomrani.dbnomics.infrastructure.adapter.out.dbnomics;

import com.amineomrani.dbnomics.application.port.out.DatasetQuery;
import com.amineomrani.dbnomics.application.port.out.ObservationSourceException;
import com.amineomrani.dbnomics.application.port.out.SourcePage;
import com.amineomrani.dbnomics.domain.model.Frequency;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import com.amineomrani.dbnomics.domain.model.SeriesKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.net.SocketTimeoutException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class DbnomicsObservationSourceTest {

    private static final String BASE_URL = "https://api.db.nomics.world/v22";
    private static final DatasetQuery UNEMPLOYMENT = DatasetQuery.wholeDataset("Eurostat", "une_rt_m");

    private MockRestServiceServer server;
    private DbnomicsObservationSource source;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        source = new DbnomicsObservationSource(builder.build(), JsonMapper.builder().build());
    }

    @Test
    void requests_one_page_of_series_with_their_observations() {
        server.expect(requestTo(startsWith(BASE_URL + "/series/Eurostat/une_rt_m")))
                .andExpect(method(HttpMethod.GET))
                .andExpect(queryParam("observations", "1"))
                .andExpect(queryParam("offset", "100"))
                .andExpect(queryParam("limit", "2"))
                .andRespond(withSuccess(new ClassPathResource("dbnomics/series-page.json"), MediaType.APPLICATION_JSON));

        source.fetchPage(UNEMPLOYMENT, 100, 2);

        server.verify();
    }

    @Test
    void returns_the_paging_information_of_the_response() {
        respondWithSeriesPage();

        SourcePage page = source.fetchPage(UNEMPLOYMENT, 0, 2);

        assertThat(page.offset()).isZero();
        assertThat(page.seriesCount()).isEqualTo(2);
        assertThat(page.totalSeries()).isEqualTo(2059);
        assertThat(page.nextOffset()).isEqualTo(2);
        assertThat(page.isLast()).isFalse();
    }

    @Test
    void turns_the_parallel_arrays_into_one_raw_observation_per_period() {
        respondWithSeriesPage();

        List<RawObservation> observations = source.fetchPage(UNEMPLOYMENT, 0, 2).observations();

        assertThat(observations).hasSize(6);
        RawObservation first = observations.getFirst();
        assertThat(first.seriesKey()).isEqualTo(new SeriesKey("Eurostat", "une_rt_m", "M.NSA.TOTAL.PC_ACT.F.AT"));
        assertThat(first.frequency()).isEqualTo(Frequency.MONTHLY);
        assertThat(first.periodCode()).isEqualTo("2025-08");
        assertThat(first.rawAmount()).isEqualTo("5.1");
        assertThat(first.areaCode()).isEqualTo("AT");
        assertThat(first.areaLabel()).isEqualTo("Austria");
        assertThat(first.unitCode()).isEqualTo("PC_ACT");
        assertThat(first.unitLabel()).isEqualTo("Percentage of population in the labour force");
        assertThat(first.dimensions()).containsEntry("sex", "F").containsEntry("s_adj", "NSA");
        assertThat(observations).extracting(RawObservation::periodCode)
                .containsExactly("2025-08", "2025-09", "2025-10", "2025-11", "2025-09", "2025-10");
    }

    @Test
    void translates_the_na_marker_into_a_missing_amount() {
        respondWithSeriesPage();

        RawObservation september = source.fetchPage(UNEMPLOYMENT, 0, 2).observations().get(1);

        assertThat(september.rawAmount()).isNull();
        assertThat(september.hasAmount()).isFalse();
    }

    @Test
    void reads_per_observation_flags_and_series_wide_flags() {
        respondWithSeriesPage();

        List<RawObservation> observations = source.fetchPage(UNEMPLOYMENT, 0, 2).observations();

        assertThat(observations).extracting(RawObservation::flag)
                .containsExactly(null, null, "b", null, "p", "p");
    }

    @Test
    void sends_dimension_filters_as_a_json_query_parameter() {
        DatasetQuery france = new DatasetQuery("Eurostat", "une_rt_m", Map.of("geo", List.of("FR")));
        server.expect(request -> {
                    String query = URLDecoder.decode(request.getURI().getRawQuery(), StandardCharsets.UTF_8);
                    assertThat(query).contains("dimensions={\"geo\":[\"FR\"]}");
                })
                .andRespond(withSuccess(new ClassPathResource("dbnomics/series-page.json"), MediaType.APPLICATION_JSON));

        source.fetchPage(france, 0, 2);

        server.verify();
    }
    
    @Test
    void reports_a_server_error_as_an_unavailable_source() {
        server.expect(requestTo(startsWith(BASE_URL))).andRespond(withServerError());

        assertThatThrownBy(() -> source.fetchPage(UNEMPLOYMENT, 0, 2))
                .isInstanceOf(ObservationSourceException.class)
                .hasMessageContaining("500")
                .extracting(failure -> ((ObservationSourceException) failure).isRetryable()).isEqualTo(true);
    }

    @Test
    void reports_a_timeout_as_an_unavailable_source() {
        server.expect(requestTo(startsWith(BASE_URL))).andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertThatThrownBy(() -> source.fetchPage(UNEMPLOYMENT, 0, 2))
                .isInstanceOf(ObservationSourceException.class)
                .hasMessageContaining("unreachable")
                .hasRootCauseInstanceOf(SocketTimeoutException.class)
                .extracting(failure -> ((ObservationSourceException) failure).isRetryable()).isEqualTo(true);
    }

    @Test
    void reports_a_client_error_as_a_failure_not_worth_retrying() {
        server.expect(requestTo(startsWith(BASE_URL))).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> source.fetchPage(UNEMPLOYMENT, 0, 2))
                .isInstanceOf(ObservationSourceException.class)
                .hasMessageContaining("404")
                .extracting(failure -> ((ObservationSourceException) failure).isRetryable()).isEqualTo(false);
    }

    private void respondWithSeriesPage() {
        server.expect(requestTo(startsWith(BASE_URL + "/series/Eurostat/une_rt_m")))
                .andRespond(withSuccess(new ClassPathResource("dbnomics/series-page.json"), MediaType.APPLICATION_JSON));
    }
}
