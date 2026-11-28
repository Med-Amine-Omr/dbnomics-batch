package com.amineomrani.dbnomics.infrastructure.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.batch.core.step.StepExecution;

import java.time.Duration;

/**
 * Logs one line when an ingestion starts and one summary line when it ends, in a key=value format
 * that log tools can parse.
 */
public class IngestionJobLoggingListener implements JobExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(IngestionJobLoggingListener.class);

    @Override
    public void beforeJob(JobExecution jobExecution) {
        log.info("Ingestion started job={} executionId={} parameters={}",
                jobExecution.getJobInstance().getJobName(), jobExecution.getId(), jobExecution.getJobParameters());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        long read = 0;
        long written = 0;
        long filtered = 0;
        long commits = 0;
        for (StepExecution step : jobExecution.getStepExecutions()) {
            read += step.getReadCount();
            written += step.getWriteCount();
            filtered += step.getFilterCount();
            commits += step.getCommitCount();
        }
        long durationMillis = jobExecution.getStartTime() == null || jobExecution.getEndTime() == null
                ? -1 : Duration.between(jobExecution.getStartTime(), jobExecution.getEndTime()).toMillis();
        log.info("Ingestion finished job={} executionId={} status={} read={} written={} filtered={} commits={} durationMs={}",
                jobExecution.getJobInstance().getJobName(), jobExecution.getId(), jobExecution.getStatus(),
                read, written, filtered, commits, durationMillis);
    }
}
