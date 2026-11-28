package com.amineomrani.dbnomics.infrastructure.adapter.in.rest;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.amineomrani.dbnomics.application.model.IngestionComparison;
import com.amineomrani.dbnomics.application.model.IngestionReport;
import com.amineomrani.dbnomics.application.model.IngestionStatus;
import com.amineomrani.dbnomics.application.model.ProcessingMode;
import com.amineomrani.dbnomics.application.port.in.IngestionAlreadyRunningException;
import com.amineomrani.dbnomics.application.port.in.IngestionNotFoundException;
import com.amineomrani.dbnomics.application.port.in.IngestionNotRestartableException;
import com.amineomrani.dbnomics.application.port.in.IngestionReportUseCase;
import com.amineomrani.dbnomics.application.port.in.RestartIngestionUseCase;
import com.amineomrani.dbnomics.application.port.in.StartIngestionCommand;
import com.amineomrani.dbnomics.application.port.in.StartIngestionUseCase;

@WebMvcTest(IngestionController.class)
class IngestionControllerTest {

    private static final Instant START = Instant.parse("2026-11-28T10:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StartIngestionUseCase startIngestion;

    @MockitoBean
    private IngestionReportUseCase ingestionReports;
    
    @MockitoBean
    private RestartIngestionUseCase restartIngestion;

    @Test
    void starts_an_ingestion_and_answers_202_with_its_location() throws Exception {
        when(startIngestion.start(new StartIngestionCommand(ProcessingMode.CHUNK, 500)))
                .thenReturn(new IngestionReport(7, ProcessingMode.CHUNK, 500, IngestionStatus.STARTING,
                        null, null, 0, 0, 0, 0, List.of()));

        mockMvc.perform(post("/api/ingestions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\": \"CHUNK\", \"chunkSize\": 500}"))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", endsWith("/api/ingestions/7")))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.mode").value("CHUNK"))
                .andExpect(jsonPath("$.chunkSize").value(500))
                .andExpect(jsonPath("$.status").value("STARTING"));
    }

    @Test
    void rejects_a_request_without_mode_with_a_problem_detail() throws Exception {
        mockMvc.perform(post("/api/ingestions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chunkSize\": 500}"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", "application/problem+json"));
        verify(startIngestion, never()).start(any());
    }

    @Test
    void rejects_a_chunk_size_in_sequential_mode() throws Exception {
        mockMvc.perform(post("/api/ingestions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\": \"SEQUENTIAL\", \"chunkSize\": 500}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid ingestion request"))
                .andExpect(jsonPath("$.detail").value("chunkSize only applies to the CHUNK mode"));
    }

    @Test
    void answers_409_when_an_ingestion_is_already_running() throws Exception {
        when(startIngestion.start(any())).thenThrow(new IngestionAlreadyRunningException("An ingestion is already running"));

        mockMvc.perform(post("/api/ingestions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\": \"SEQUENTIAL\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Ingestion already running"));
    }

    @Test
    void returns_the_state_and_metrics_of_an_ingestion() throws Exception {
        when(ingestionReports.get(7)).thenReturn(new IngestionReport(7, ProcessingMode.SEQUENTIAL, null,
                IngestionStatus.COMPLETED, START, START.plusMillis(9_000), 15_000, 14_200, 800, 15_001, List.of()));

        mockMvc.perform(get("/api/ingestions/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.durationMillis").value(9_000))
                .andExpect(jsonPath("$.commitCount").value(15_001));
    }

    @Test
    void answers_404_with_a_problem_detail_for_an_unknown_ingestion() throws Exception {
        when(ingestionReports.get(42)).thenThrow(new IngestionNotFoundException("No ingestion with id 42"));

        mockMvc.perform(get("/api/ingestions/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Ingestion not found"))
                .andExpect(jsonPath("$.detail").value("No ingestion with id 42"));
    }

    @Test
    void returns_the_comparison_of_both_modes() throws Exception {
        IngestionReport sequential = new IngestionReport(1, ProcessingMode.SEQUENTIAL, null, IngestionStatus.COMPLETED,
                START, START.plusMillis(9_000), 15_000, 14_200, 800, 15_001, List.of());
        IngestionReport chunk = new IngestionReport(2, ProcessingMode.CHUNK, 100, IngestionStatus.COMPLETED,
                START, START.plusMillis(1_200), 15_000, 14_200, 800, 150, List.of());
        when(ingestionReports.compareLatest()).thenReturn(IngestionComparison.of(sequential, chunk));

        mockMvc.perform(get("/api/ingestions/comparison"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sameInput").value(true))
                .andExpect(jsonPath("$.speedUp").value(7.5))
                .andExpect(jsonPath("$.commitReduction").value(100.01))
                .andExpect(jsonPath("$.sequential.id").value(1))
                .andExpect(jsonPath("$.chunk.chunkSize").value(100));
    }
    
    @Test
    void restarts_a_failed_ingestion_and_answers_202_with_the_location_of_the_new_execution() throws Exception {
        when(restartIngestion.restart(7)).thenReturn(new IngestionReport(8, ProcessingMode.CHUNK, 500,
                IngestionStatus.STARTING, null, null, 0, 0, 0, 0, List.of()));

        mockMvc.perform(post("/api/ingestions/7/restart"))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", endsWith("/api/ingestions/8")))
                .andExpect(jsonPath("$.id").value(8));
    }

    @Test
    void answers_409_when_restarting_an_ingestion_that_did_not_fail() throws Exception {
        when(restartIngestion.restart(7)).thenThrow(new IngestionNotRestartableException("Ingestion 7 is COMPLETED"));

        mockMvc.perform(post("/api/ingestions/7/restart"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Ingestion not restartable"));
    }
}
