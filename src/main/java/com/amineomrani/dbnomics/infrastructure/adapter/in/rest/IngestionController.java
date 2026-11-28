package com.amineomrani.dbnomics.infrastructure.adapter.in.rest;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.amineomrani.dbnomics.application.model.IngestionReport;
import com.amineomrani.dbnomics.application.port.in.IngestionReportUseCase;
import com.amineomrani.dbnomics.application.port.in.RestartIngestionUseCase;
import com.amineomrani.dbnomics.application.port.in.StartIngestionCommand;
import com.amineomrani.dbnomics.application.port.in.StartIngestionUseCase;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Inbound REST adapter: starts ingestions and reports on them.
 */
@Tag(name = "Ingestions", description = "Run the DBnomics ingestion in sequential or chunk mode and compare both")
@RestController
@RequestMapping("/api/ingestions")
class IngestionController {

	private final StartIngestionUseCase startIngestion;
	private final RestartIngestionUseCase restartIngestion;
	private final IngestionReportUseCase ingestionReports;

	IngestionController(StartIngestionUseCase startIngestion, RestartIngestionUseCase restartIngestion,
			IngestionReportUseCase ingestionReports) {
		this.startIngestion = startIngestion;
		this.restartIngestion = restartIngestion;
		this.ingestionReports = ingestionReports;
	}

	@Operation(summary = "Start an ingestion", description = "Starts the ingestion in the background and returns immediately (202 Accepted). "
			+ "Follow its progress with the URL of the Location header.")
	@PostMapping
	ResponseEntity<IngestionResponse> start(@Valid @RequestBody StartIngestionRequest request) {
		IngestionReport report = startIngestion.start(new StartIngestionCommand(request.mode(), request.chunkSize()));
		URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
				.buildAndExpand(report.executionId()).toUri();
		return ResponseEntity.accepted().location(location).body(IngestionResponse.from(report));
	}

	@Operation(summary = "Get an ingestion", description = "Status and metrics of an ingestion execution.")
	@GetMapping("/{id}")
	IngestionResponse get(@PathVariable long id) {
		return IngestionResponse.from(ingestionReports.get(id));
	}

	@Operation(summary = "Compare the latest sequential and chunk ingestions", description = "Requires at least one completed ingestion in each mode.")
	@GetMapping("/comparison")
	ComparisonResponse compareLatest() {
		return ComparisonResponse.from(ingestionReports.compareLatest());
	}

	@Operation(summary = "Restart a failed ingestion", description = "Starts a new execution that resumes after the last committed observation (202 Accepted).")
	@PostMapping("/{id}/restart")
	ResponseEntity<IngestionResponse> restart(@PathVariable long id) {
		IngestionReport report = restartIngestion.restart(id);
		URI location = ServletUriComponentsBuilder.fromCurrentContextPath().path("/api/ingestions/{id}")
				.buildAndExpand(report.executionId()).toUri();
		return ResponseEntity.accepted().location(location).body(IngestionResponse.from(report));
	}
}
