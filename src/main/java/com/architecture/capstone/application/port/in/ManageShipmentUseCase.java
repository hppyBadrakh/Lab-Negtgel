package com.architecture.capstone.application.port.in;

import com.architecture.capstone.application.command.CreateShipmentCommand;
import com.architecture.capstone.application.command.ParcelData;
import com.architecture.capstone.application.command.RecordScanCommand;
import com.architecture.capstone.application.view.ShipmentView;
import java.util.UUID;

/** Inbound (driving) port used by the REST adapter for the shipment lifecycle. */
public interface ManageShipmentUseCase {
    ShipmentView createShipment(CreateShipmentCommand command);

    ShipmentView getShipment(UUID shipmentId);

    ShipmentView addParcel(UUID shipmentId, ParcelData parcel);

    void removeParcel(UUID shipmentId, UUID parcelId);

    ShipmentView bookShipment(UUID shipmentId);

    ShipmentView recordScan(UUID shipmentId, RecordScanCommand command);

    ShipmentView cancelShipment(UUID shipmentId, String reason);
}
