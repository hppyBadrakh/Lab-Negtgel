package com.architecture.capstone.application.command;

import com.architecture.capstone.domain.shipment.ServiceLevel;
import java.util.List;

public record CreateShipmentCommand(AddressData sender, AddressData recipient, ServiceLevel serviceLevel,
                                    List<ParcelData> parcels) {
    public CreateShipmentCommand {
        parcels = parcels == null ? List.of() : List.copyOf(parcels);
    }
}
