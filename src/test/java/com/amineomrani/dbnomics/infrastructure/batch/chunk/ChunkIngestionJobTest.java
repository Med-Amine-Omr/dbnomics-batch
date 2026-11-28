package com.amineomrani.dbnomics.infrastructure.batch.chunk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.step.StepExecution;
import org.springframework.batch.test.JobOperatorTestUtils;
import org.springframework.batch.test.JobRepositoryTestUtils;
import org.springframework.batch.test.context.SpringBatchTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.amineomrani.dbnomics.TestcontainersConfiguration;
import com.amineomrani.dbnomics.application.port.out.ObservationSource;
import com.amineomrani.dbnomics.application.port.out.SourcePage;
import com.amineomrani.dbnomics.domain.model.Frequency;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import com.amineomrani.dbnomics.domain.model.SeriesKey;
import com.amineomrani.dbnomics.infrastructure.batch.sequential.SequentialIngestionJobConfiguration;

@SpringBootTest
@SpringBatchTest
@Import(TestcontainersConfiguration.class)
class ChunkIngestionJobTest {

    @MockitoBean
    private ObservationSource source;

    @Autowired
    private JobOperatorTestUtils jobOperatorTestUtils;

    @Autowired
    private JobRepositoryTestUtils jobRepositoryTestUtils;

    @Autowired
    @Qualifier(ChunkIngestionJobConfiguration.JOB_NAME)
    private Job chunkIngestionJob;

    @Autowired
    @Qualifier(SequentialIngestionJobConfiguration.JOB_NAME)
    private Job sequentialIngestionJob;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void setUp() {
        jobRepositoryTestUtils.removeJobExecutions();
        jdbc.sql("TRUNCATE TABLE observation").update();
        givenFiveObservationsWithOneMissingValue();
    }

    /** Five observations are read: a chunk counts read items, filtered ones included. */
    @ParameterizedTest(name = "chunk size {0}: {1} commits")
    @CsvSource({
            "10, 1",
            "2,  3",
            "1,  5"
    })
    void writes_one_transaction_per_chunk(long chunkSize, long expectedCommits) throws Exception {
        jobOperatorTestUtils.setJob(chunkIngestionJob);
        JobExecution execution = jobOperatorTestUtils.startJob(chunkSize(chunkSize));

        assertThat(execution.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        StepExecution step = execution.getStepExecutions().iterator().next();
        assertThat(step.getReadCount()).isEqualTo(5);
        assertThat(step.getWriteCount()).isEqualTo(4);
        assertThat(step.getFilterCount()).isEqualTo(1);
        assertThat(step.getCommitCount()).isEqualTo(expectedCommits);
        assertThat(storedPeriods()).containsExactly("2024-01", "2024-02", "2024-04", "2024-05");
    }

    @Test
    void uses_the_configured_chunk_size_when_no_parameter_is_given() throws Exception {
        jobOperatorTestUtils.setJob(chunkIngestionJob);

        JobExecution execution = jobOperatorTestUtils.startJob();

        assertThat(execution.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(execution.getStepExecutions().iterator().next().getCommitCount()).isEqualTo(1);
    }

    @Test
    void stores_exactly_the_same_data_as_the_sequential_job() throws Exception {
        jobOperatorTestUtils.setJob(sequentialIngestionJob);
        jobOperatorTestUtils.startJob();
        List<Map<String, Object>> storedBySequentialJob = storedRows();

        jdbc.sql("TRUNCATE TABLE observation").update();
        jobOperatorTestUtils.setJob(chunkIngestionJob);
        jobOperatorTestUtils.startJob(chunkSize(2));

        assertThat(storedRows()).isEqualTo(storedBySequentialJob);
    }

    /**
     * Unique parameters with the given chunk size. Deliberately does not return a {@code JobExecution}:
     * {@code @SpringBatchTest} listeners would call any such method of the test class.
     */
    private JobParameters chunkSize(long chunkSize) {
        return jobOperatorTestUtils.getUniqueJobParametersBuilder()
                .addLong(ChunkIngestionJobConfiguration.CHUNK_SIZE_PARAMETER, chunkSize)
                .toJobParameters();
    }

    /** Page 1: four observations, one without value. Page 2: one observation. */
    private void givenFiveObservationsWithOneMissingValue() {
        when(source.fetchPage(any(), eq(0), anyInt())).thenReturn(new SourcePage(List.of(
                raw("M.NSA.TOTAL.PC_ACT.F.FR", "2024-01", "7.1"),
                raw("M.NSA.TOTAL.PC_ACT.F.FR", "2024-02", "7.2"),
                raw("M.NSA.TOTAL.PC_ACT.M.FR", "2024-03", null),
                raw("M.NSA.TOTAL.PC_ACT.M.FR", "2024-04", "7.4")), 0, 2, 3));
        when(source.fetchPage(any(), eq(2), anyInt())).thenReturn(new SourcePage(List.of(
                raw("M.NSA.TOTAL.PC_ACT.T.FR", "2024-05", "7.5")), 2, 1, 3));
    }

    private List<String> storedPeriods() {
        return jdbc.sql("SELECT period_code FROM observation ORDER BY period_code").query(String.class).list();
    }

    private List<Map<String, Object>> storedRows() {
        return jdbc.sql("""
                SELECT provider_code, dataset_code, series_code, period_code, series_name, frequency,
                       period_start, period_end, amount, unit_code, unit_label, status,
                       area_code, area_label, area_type, area_iso_code, dimensions::text AS dimensions
                FROM observation
                ORDER BY series_code, period_code
                """).query().listOfRows();
    }

    private static RawObservation raw(String seriesCode, String periodCode, String amount) {
        return new RawObservation(new SeriesKey("Eurostat", "une_rt_m", seriesCode), "Unemployment rate - France",
                Frequency.MONTHLY, periodCode, amount, null, "FR", "France", "PC_ACT", null, Map.of("geo", "FR"));
    }
}
