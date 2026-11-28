package com.amineomrani.dbnomics.infrastructure.adapter.in.rest;

import com.amineomrani.dbnomics.TestcontainersConfiguration;
import com.amineomrani.dbnomics.application.port.out.ObservationSource;
import com.amineomrani.dbnomics.application.port.out.ObservationSourceException;
import com.amineomrani.dbnomics.application.port.out.SourcePage;
import com.amineomrani.dbnomics.domain.model.Frequency;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import com.amineomrani.dbnomics.domain.model.SeriesKey;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.batch.test.JobRepositoryTestUtils;
import org.springframework.batch.test.context.SpringBatchTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End to end: HTTP request, asynchronous Spring Batch jobs, PostgreSQL, comparison.
 */
@SpringBootTest
@AutoConfigureMockMvc
@SpringBatchTest
@Import(TestcontainersConfiguration.class)
class IngestionApiIntegrationTest {

    @MockitoBean
    private ObservationSource source;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JobRepositoryTestUtils jobRepositoryTestUtils;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void setUp() {
        jobRepositoryTestUtils.removeJobExecutions();
        jdbc.sql("TRUNCATE TABLE observation").update();
        when(source.fetchPage(any(), eq(0), anyInt())).thenReturn(new SourcePage(List.of(
                raw("2024-01", "7.1"), raw("2024-02", "7.2"), raw("2024-03", null), raw("2024-04", "7.4")), 0, 1, 2));
        when(source.fetchPage(any(), eq(1), anyInt())).thenReturn(new SourcePage(List.of(
                raw("2024-05", "7.5")), 1, 1, 2));
    }

    @Test
    void runs_both_modes_in_the_background_then_compares_them() throws Exception {
        long sequentialId = start("{\"mode\": \"SEQUENTIAL\"}");
        awaitCompletion(sequentialId);

        long chunkId = start("{\"mode\": \"CHUNK\", \"chunkSize\": 2}");
        awaitCompletion(chunkId);

        mockMvc.perform(get("/api/ingestions/comparison"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sequential.id").value(sequentialId))
                .andExpect(jsonPath("$.sequential.commitCount").value(6))
                .andExpect(jsonPath("$.chunk.id").value(chunkId))
                .andExpect(jsonPath("$.chunk.chunkSize").value(2))
                .andExpect(jsonPath("$.chunk.commitCount").value(3))
                .andExpect(jsonPath("$.sameInput").value(true))
                .andExpect(jsonPath("$.commitReduction").value(2.0));
        assertThat(jdbc.sql("SELECT count(*) FROM observation").query(Long.class).single()).isEqualTo(4);
    }

    @Test
    void reports_why_an_ingestion_failed() throws Exception {
        when(source.fetchPage(any(), anyInt(), anyInt()))
                .thenThrow(new ObservationSourceException("DBnomics answered 503 SERVICE_UNAVAILABLE", true));

        long id = start("{\"mode\": \"CHUNK\"}");
        await().atMost(Duration.ofSeconds(30)).until(() -> "FAILED".equals(statusOf(id)));

        mockMvc.perform(get("/api/ingestions/{id}", id))
                .andExpect(jsonPath("$.failures[0]").value(org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.containsString("ObservationSourceException"),
                        org.hamcrest.Matchers.containsString("503"))));
    }

    @Test
    void cannot_compare_before_running_both_modes() throws Exception {
        mockMvc.perform(get("/api/ingestions/comparison"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("SEQUENTIAL")));
    }

    private long start(String body) throws Exception {
        String response = mockMvc.perform(post("/api/ingestions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private void awaitCompletion(long id) {
        await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofMillis(100))
                .until(() -> "COMPLETED".equals(statusOf(id)));
    }

    private String statusOf(long id) throws Exception {
        String response = mockMvc.perform(get("/api/ingestions/{id}", id))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.status");
    }

    private static RawObservation raw(String periodCode, String amount) {
        return new RawObservation(new SeriesKey("Eurostat", "une_rt_m", "M.NSA.TOTAL.PC_ACT.T.FR"), "Unemployment rate - France",
                Frequency.MONTHLY, periodCode, amount, null, "FR", "France", "PC_ACT", null, Map.of("geo", "FR"));
    }
    
    @Test
    void restarts_a_failed_ingestion_from_where_it_stopped() throws Exception {
        when(source.fetchPage(any(), eq(1), anyInt()))
                .thenThrow(new ObservationSourceException("DBnomics is unreachable", true))
                .thenReturn(new SourcePage(List.of(raw("2024-05", "7.5")), 1, 1, 2));

        long failedId = start("{\"mode\": \"SEQUENTIAL\"}");
        await().atMost(Duration.ofSeconds(30)).until(() -> "FAILED".equals(statusOf(failedId)));
        mockMvc.perform(get("/api/ingestions/{id}", failedId))
                .andExpect(jsonPath("$.readCount").value(4))
                .andExpect(jsonPath("$.writeCount").value(3));

        String response = mockMvc.perform(post("/api/ingestions/{id}/restart", failedId))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        long restartedId = ((Number) JsonPath.read(response, "$.id")).longValue();
        awaitCompletion(restartedId);

        mockMvc.perform(get("/api/ingestions/{id}", restartedId))
                .andExpect(jsonPath("$.readCount").value(1))
                .andExpect(jsonPath("$.writeCount").value(1));
        assertThat(jdbc.sql("SELECT period_code FROM observation ORDER BY period_code").query(String.class).list())
                .containsExactly("2024-01", "2024-02", "2024-04", "2024-05");
    }

    @Test
    void refuses_to_restart_a_completed_ingestion() throws Exception {
        long id = start("{\"mode\": \"CHUNK\"}");
        awaitCompletion(id);

        mockMvc.perform(post("/api/ingestions/{id}/restart", id))
                .andExpect(status().isConflict());
    }
}
