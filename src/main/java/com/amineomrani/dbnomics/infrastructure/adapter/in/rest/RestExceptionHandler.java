package com.amineomrani.dbnomics.infrastructure.adapter.in.rest;

import com.amineomrani.dbnomics.application.port.in.IngestionAlreadyRunningException;
import com.amineomrani.dbnomics.application.port.in.IngestionNotFoundException;
import com.amineomrani.dbnomics.application.port.in.InvalidIngestionCommandException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns application errors into RFC 9457 problem details.
 *
 * <p>Extends {@link ResponseEntityExceptionHandler}, which already answers Spring MVC errors
 * (invalid body, unreadable JSON, unknown route...) with problem details.
 */
@RestControllerAdvice
class RestExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(IngestionNotFoundException.class)
    ProblemDetail handleNotFound(IngestionNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Ingestion not found", exception.getMessage());
    }

    @ExceptionHandler(IngestionAlreadyRunningException.class)
    ProblemDetail handleAlreadyRunning(IngestionAlreadyRunningException exception) {
        return problem(HttpStatus.CONFLICT, "Ingestion already running", exception.getMessage());
    }

    @ExceptionHandler(InvalidIngestionCommandException.class)
    ProblemDetail handleInvalidCommand(InvalidIngestionCommandException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid ingestion request", exception.getMessage());
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
