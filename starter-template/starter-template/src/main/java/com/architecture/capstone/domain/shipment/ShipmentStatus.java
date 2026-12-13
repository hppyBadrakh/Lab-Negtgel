package com.architecture.capstone.domain.shipment;

/** Lifecycle of a shipment. Transitions are enforced exclusively by the {@link Shipment} aggregate. */
public enum ShipmentStatus {
    DRAFT,
    BOOKED,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    RETURNED_TO_SENDER,
    CANCELLED;

    public boolean isTerminal() {
        return this == DELIVERED || this == RETURNED_TO_SENDER || this == CANCELLED;
    }
}
