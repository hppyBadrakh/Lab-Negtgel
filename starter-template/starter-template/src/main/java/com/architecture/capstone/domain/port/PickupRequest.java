package com.architecture.capstone.domain.port;

import com.architecture.capstone.domain.shipment.Address;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.Shipment;
import com.architecture.capstone.domain.shipment.ShipmentId;
import com.architecture.capstone.domain.shipment.TrackingNumber;
import com.architecture.capstone.domain.shipment.Weight;

/** What we tell a line-haul carrier, expressed in OUR ubiquitous language (the adapter translates). */
public record PickupRequest(ShipmentId shipmentId, TrackingNumber trackingNumber, Address pickupAddress,
                            ServiceLevel serviceLevel, int parcelCount, Weight totalActualWeight) {

    public static PickupRequest of(Shipment shipment) {
        return new PickupRequest(shipment.id(), shipment.trackingNumber(), shipment.sender(), shipment.serviceLevel(),
                shipment.parcels().size(), shipment.totalActualWeight());
    }
}
