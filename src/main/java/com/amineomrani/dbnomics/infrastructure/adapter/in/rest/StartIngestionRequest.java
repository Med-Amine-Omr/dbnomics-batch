package com.amineomrani.dbnomics.infrastructure.adapter.in.rest;

import com.amineomrani.dbnomics.application.model.ProcessingMode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Body of {@code POST /api/ingestions}.
 *
 * @param mode      processing mode
 * @param chunkSize chunk size, for the {@code CHUNK} mode only; the configured default is used when omitted
 */
record StartIngestionRequest(
        @Schema(example = "CHUNK") @NotNull ProcessingMode mode,
        @Schema(example = "100") @Positive Integer chunkSize) {
}
