package com.architecture.capstone.domain.shipment.event;

import com.architecture.capstone.domain.shared.Money;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.ShipmentId;
import com.architecture.capstone.domain.shipment.TrackingNumber;
import com.architecture.capstone.domain.shipment.Weight;
import java.time.Instant;
import java.util.UUID;

public record ShipmentBookedEvent(UUID eventId, ShipmentId shipmentId, TrackingNumber trackingNumber,
                                  ServiceLevel serviceLevel, Weight chargeableWeight, Money price,
                                  Instant occurredAt) implements ShipmentEvent {
}
