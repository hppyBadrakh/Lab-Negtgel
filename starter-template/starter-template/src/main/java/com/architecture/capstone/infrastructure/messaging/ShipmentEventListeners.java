package com.architecture.capstone.infrastructure.messaging;

import com.architecture.capstone.domain.shipment.event.CarrierPickupRequestedEvent;
import com.architecture.capstone.domain.shipment.event.DeliveryAttemptFailedEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentBookedEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentCancelledEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentDeliveredEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentOutForDeliveryEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentReturnedToSenderEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Asynchronous side-channel consumers (GoF Observer via Spring's event multicaster).
 * Represent the downstream Customer Notification and Audit contexts.
 */
@Component
public class ShipmentEventListeners {

    private static final Logger log = LoggerFactory.getLogger(ShipmentEventListeners.class);
    private final AuditTrail auditTrail;

    public ShipmentEventListeners(AuditTrail auditTrail) {
        this.auditTrail = auditTrail;
    }

    @Async
    @EventListener
    public void audit(ShipmentEvent event) {
        auditTrail.append(new AuditTrail.Entry(event.eventId(), event.getClass().getSimpleName(),
                event.trackingNumber().value(), Thread.currentThread().getName(), event.occurredAt()));
    }

    /** Exhaustive switch over the sealed hierarchy: a new event type will not compile until handled here. */
    @Async
    @EventListener
    public void notifyCustomer(ShipmentEvent event) {
        String message = switch (event) {
            case ShipmentBookedEvent e -> "Your shipment " + e.trackingNumber() + " is booked (" + e.price() + ").";
            case CarrierPickupRequestedEvent e -> "Pickup for " + e.trackingNumber() + ": " + e.bookingStatus() + ".";
            case ShipmentOutForDeliveryEvent e -> "Shipment " + e.trackingNumber() + " is out for delivery today.";
            case DeliveryAttemptFailedEvent e -> "Delivery attempt " + e.attemptNumber() + " for " + e.trackingNumber() + " failed.";
            case ShipmentDeliveredEvent e -> "Shipment " + e.trackingNumber() + " was delivered at " + e.location() + ".";
            case ShipmentReturnedToSenderEvent e -> "Shipment " + e.trackingNumber() + " is being returned to sender.";
            case ShipmentCancelledEvent e -> "Shipment " + e.trackingNumber() + " was cancelled: " + e.reason();
        };
        log.info("[notification] {}", message);
    }
}
