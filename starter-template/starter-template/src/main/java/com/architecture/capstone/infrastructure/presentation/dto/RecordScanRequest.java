package com.architecture.capstone.infrastructure.presentation.dto;

import com.architecture.capstone.application.command.RecordScanCommand;
import com.architecture.capstone.domain.shipment.ScanType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record RecordScanRequest(
        @NotNull ScanType scanType,
        @Schema(example = "Ulaanbaatar Central Hub") @NotBlank @Size(max = 120) String location,
        @Schema(description = "Scan time (UTC). Defaults to server time when omitted.") Instant occurredAt) {

    public RecordScanCommand toCommand() {
        return new RecordScanCommand(scanType, location, occurredAt);
    }
}
