package com.architecture.capstone.application.command;

import com.architecture.capstone.domain.shipment.ServiceLevel;
import java.util.List;

public record QuoteCommand(ServiceLevel serviceLevel, String originCountry, String destinationCountry,
                           List<ParcelData> parcels) {
    public QuoteCommand {
        parcels = parcels == null ? List.of() : List.copyOf(parcels);
    }
}
