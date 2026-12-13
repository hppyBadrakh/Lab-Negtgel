package com.architecture.capstone.domain.shipment.event;

import com.architecture.capstone.domain.shipment.CarrierBookingStatus;
import com.architecture.capstone.domain.shipment.ShipmentId;
import com.architecture.capstone.domain.shipment.TrackingNumber;
import java.time.Instant;
import java.util.UUID;

public record CarrierPickupRequestedEvent(UUID eventId, ShipmentId shipmentId, TrackingNumber trackingNumber,
                                          CarrierBookingStatus bookingStatus, String carrierReference,
                                          Instant occurredAt) implements ShipmentEvent {
}
