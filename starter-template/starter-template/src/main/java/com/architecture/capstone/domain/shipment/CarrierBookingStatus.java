package com.architecture.capstone.domain.shipment;

public enum CarrierBookingStatus {
    /** Carrier accepted the pickup and returned a confirmation number. */
    CONFIRMED,
    /** Carrier was unreachable or rejected the request; pickup is queued for a later retry (degraded mode). */
    PENDING_CONFIRMATION
}
