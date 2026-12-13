package com.architecture.capstone.domain.shipment;

import java.util.Objects;
import java.util.UUID;

/** Identity of the Shipment aggregate. */
public record ShipmentId(UUID value) {
    public ShipmentId {
        Objects.requireNonNull(value, "shipment id is required");
    }

    public static ShipmentId newId() {
        return new ShipmentId(UUID.randomUUID());
    }

    public static ShipmentId of(UUID value) {
        return new ShipmentId(value);
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
