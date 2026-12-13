package com.architecture.capstone.domain.shipment;

import java.time.Instant;
import java.util.Objects;

/** Immutable Value Object: one checkpoint in the shipment's tracking history. */
public record TrackingEvent(ScanType scanType, String location, Instant occurredAt) {
    public TrackingEvent {
        Objects.requireNonNull(scanType, "scan type is required");
        Objects.requireNonNull(occurredAt, "occurredAt is required");
        if (location == null || location.isBlank()) {
            throw new IllegalArgumentException("scan location is required");
        }
        location = location.trim();
        if (location.length() > 120) {
            throw new IllegalArgumentException("scan location must be at most 120 characters");
        }
    }
}
