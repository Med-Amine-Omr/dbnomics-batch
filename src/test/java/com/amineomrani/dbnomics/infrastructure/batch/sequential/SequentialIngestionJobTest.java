package com.amineomrani.dbnomics.infrastructure.batch.sequential;

import com.amineomrani.dbnomics.TestcontainersConfiguration;
import com.amineomrani.dbnomics.application.port.out.ObservationSource;
import com.amineomrani.dbnomics.application.port.out.ObservationSourceException;
import com.amineomrani.dbnomics.application.port.out.SourcePage;
import com.amineomrani.dbnomics.domain.model.Frequency;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import com.amineomrani.dbnomics.domain.model.SeriesKey;
import com.amineomrani.dbnomics.infrastructure.batch.sequential.SequentialIngestionJobConfiguration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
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

import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@SpringBootTest
@SpringBatchTest
@ExtendWith(OutputCaptureExtension.class)
@Import(TestcontainersConfiguration.class)
class SequentialIngestionJobTest {

    @MockitoBean
    private ObservationSource source;

    @Autowired
    private JobOperatorTestUtils jobOperatorTestUtils;

    @Autowired
    private JobRepositoryTestUtils jobRepositoryTestUtils;

    @Autowired
    @Qualifier(SequentialIngestionJobConfiguration.JOB_NAME)
    private Job sequentialIngestionJob;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void setUp() {
        jobOperatorTestUtils.setJob(sequentialIngestionJob);
        jobRepositoryTestUtils.removeJobExecutions();
        jdbc.sql("TRUNCATE TABLE observation").update();
    }

    @Test
    void stores_valid_observations_one_transaction_each_and_filters_rejected_ones() throws Exception {
        givenTwoPagesWithOneMissingValue();

        JobExecution execution = jobOperatorTestUtils.startJob();

        assertThat(execution.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        StepExecution step = execution.getStepExecutions().iterator().next();
        assertThat(step.getReadCount()).isEqualTo(4);
        assertThat(step.getWriteCount()).isEqualTo(3);
        assertThat(step.getFilterCount()).isEqualTo(1);
        assertThat(step.getCommitCount()).isEqualTo(5);
        assertThat(storedPeriods()).containsExactly("2024-01", "2024-02", "2024-04");
    }

    @Test
    void running_the_job_twice_does_not_create_duplicates() throws Exception {
        givenTwoPagesWithOneMissingValue();

        jobOperatorTestUtils.startJob();
        JobExecution second = jobOperatorTestUtils.startJob();

        assertThat(second.getStatus()).isEqualTo(BatchStatus.COMPLETED);
        assertThat(storedPeriods()).hasSize(3);
    }

    @Test
    void fails_when_the_source_is_unavailable() throws Exception {
        when(source.fetchPage(any(), anyInt(), anyInt()))
                .thenThrow(new ObservationSourceException("DBnomics answered 503 SERVICE_UNAVAILABLE", true));

        JobExecution execution = jobOperatorTestUtils.startJob();

        assertThat(execution.getStatus()).isEqualTo(BatchStatus.FAILED);
        assertThat(execution.getAllFailureExceptions())
                .anySatisfy(failure -> assertThat(failure).isInstanceOf(ObservationSourceException.class));
    }
    
    @Test
    void logs_a_summary_when_the_job_ends(CapturedOutput output) throws Exception {
        givenTwoPagesWithOneMissingValue();

        jobOperatorTestUtils.startJob();

        assertThat(output).contains("Ingestion finished job=sequentialIngestionJob")
                .contains("status=COMPLETED read=4 written=3 filtered=1 commits=5");
    }

    /** Page 1: two series, three observations, one without value. Page 2: one series, one observation. */
    private void givenTwoPagesWithOneMissingValue() {
        when(source.fetchPage(any(), eq(0), anyInt())).thenReturn(new SourcePage(List.of(
                raw("M.NSA.TOTAL.PC_ACT.F.FR", "2024-01", "7.1"),
                raw("M.NSA.TOTAL.PC_ACT.F.FR", "2024-02", "7.2"),
                raw("M.NSA.TOTAL.PC_ACT.M.FR", "2024-03", null)), 0, 2, 3));
        when(source.fetchPage(any(), eq(2), anyInt())).thenReturn(new SourcePage(List.of(
                raw("M.NSA.TOTAL.PC_ACT.T.FR", "2024-04", "7.4")), 2, 1, 3));
    }

    private List<String> storedPeriods() {
        return jdbc.sql("SELECT period_code FROM observation ORDER BY period_code").query(String.class).list();
    }

    private static RawObservation raw(String seriesCode, String periodCode, String amount) {
        return new RawObservation(new SeriesKey("Eurostat", "une_rt_m", seriesCode), "Unemployment rate - France",
                Frequency.MONTHLY, periodCode, amount, null, "FR", "France", "PC_ACT", null, Map.of("geo", "FR"));
    }
}
