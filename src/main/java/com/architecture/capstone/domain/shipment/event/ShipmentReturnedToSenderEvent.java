package com.architecture.capstone.domain.shipment.event;

import com.architecture.capstone.domain.shipment.ShipmentId;
import com.architecture.capstone.domain.shipment.TrackingNumber;
import java.time.Instant;
import java.util.UUID;

public record ShipmentReturnedToSenderEvent(UUID eventId, ShipmentId shipmentId, TrackingNumber trackingNumber,
                                            int failedAttempts, Instant occurredAt) implements ShipmentEvent {
}
