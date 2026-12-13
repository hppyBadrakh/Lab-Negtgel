package com.architecture.capstone.application;

/** No shipment exists for the given identifier. Mapped to HTTP 404. */
public class ShipmentNotFoundException extends RuntimeException {
    public ShipmentNotFoundException(String identifier) {
        super("No shipment found for " + identifier);
    }
}
