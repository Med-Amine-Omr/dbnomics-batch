package com.amineomrani.dbnomics.infrastructure.batch;

import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.listener.StepExecutionListener;
import org.springframework.batch.core.step.StepExecution;

/**
 * Records the root cause of a failed ingestion step in the step execution context.
 *
 * <p>Failure exceptions are only kept in memory, and the persisted exit message is a stack trace truncated
 * by Spring Batch: in chunk mode, the root cause lies beyond the truncation, below a generic
 * "Unable to process chunk" exception. The execution context, unlike the exit message, is stored in full.
 */
public class IngestionFailureListener implements StepExecutionListener {

    static final String ROOT_CAUSE_KEY = "ingestion.failureRootCause";

    @Override
    public ExitStatus afterStep(StepExecution stepExecution) {
        stepExecution.getFailureExceptions().stream()
                .findFirst()
                .map(IngestionFailureListener::rootCauseOf)
                .ifPresent(rootCause -> stepExecution.getExecutionContext()
                        .putString(ROOT_CAUSE_KEY, rootCause.getClass().getSimpleName() + ": " + rootCause.getMessage()));
        return null;
    }

    private static Throwable rootCauseOf(Throwable failure) {
        Throwable cause = failure;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        return cause;
    }
}
