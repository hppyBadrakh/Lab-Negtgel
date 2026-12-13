package com.architecture.capstone.infrastructure.presentation.dto;

import com.architecture.capstone.application.command.CreateShipmentCommand;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateShipmentRequest(
        @NotNull @Valid AddressRequest sender,
        @NotNull @Valid AddressRequest recipient,
        @NotNull ServiceLevel serviceLevel,
        @Size(max = 20) List<@Valid @NotNull ParcelRequest> parcels) {

    public CreateShipmentCommand toCommand() {
        return new CreateShipmentCommand(sender.toData(), recipient.toData(), serviceLevel,
                parcels == null ? List.of() : parcels.stream().map(ParcelRequest::toData).toList());
    }
}
