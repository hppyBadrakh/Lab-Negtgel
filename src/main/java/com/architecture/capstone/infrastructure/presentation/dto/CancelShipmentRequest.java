package com.architecture.capstone.infrastructure.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelShipmentRequest(@Schema(example = "Customer changed their mind") @NotBlank @Size(max = 250) String reason) {
}
