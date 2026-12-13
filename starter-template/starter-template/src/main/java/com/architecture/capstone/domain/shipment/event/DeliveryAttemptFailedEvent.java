package com.architecture.capstone.domain.shipment.event;

import com.architecture.capstone.domain.shipment.ShipmentId;
import com.architecture.capstone.domain.shipment.TrackingNumber;
import java.time.Instant;
import java.util.UUID;

public record DeliveryAttemptFailedEvent(UUID eventId, ShipmentId shipmentId, TrackingNumber trackingNumber,
                                         int attemptNumber, Instant occurredAt) implements ShipmentEvent {
}
