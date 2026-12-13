package com.architecture.capstone.infrastructure.presentation.dto;

import com.architecture.capstone.application.command.QuoteCommand;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record QuoteRequest(
        @NotNull ServiceLevel serviceLevel,
        @Schema(example = "MN") @NotNull @Pattern(regexp = "^[A-Z]{2}$") String originCountry,
        @Schema(example = "CN") @NotNull @Pattern(regexp = "^[A-Z]{2}$") String destinationCountry,
        @NotEmpty @Size(max = 20) List<@Valid @NotNull ParcelRequest> parcels) {

    public QuoteCommand toCommand() {
        return new QuoteCommand(serviceLevel, originCountry, destinationCountry,
                parcels.stream().map(ParcelRequest::toData).toList());
    }
}
