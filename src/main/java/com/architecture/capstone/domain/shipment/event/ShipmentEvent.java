package com.architecture.capstone.domain.shipment.event;

import com.architecture.capstone.domain.shared.DomainEvent;
import com.architecture.capstone.domain.shipment.ShipmentId;
import com.architecture.capstone.domain.shipment.TrackingNumber;

/**
 * Closed hierarchy of facts emitted by the Shipment aggregate. {@code sealed} lets listeners use exhaustive
 * pattern-matching {@code switch} - adding an event forces every consumer to handle it at compile time.
 */
public sealed interface ShipmentEvent extends DomainEvent
        permits ShipmentBookedEvent, CarrierPickupRequestedEvent, ShipmentOutForDeliveryEvent,
                DeliveryAttemptFailedEvent, ShipmentDeliveredEvent, ShipmentReturnedToSenderEvent,
                ShipmentCancelledEvent {

    ShipmentId shipmentId();

    TrackingNumber trackingNumber();
}
