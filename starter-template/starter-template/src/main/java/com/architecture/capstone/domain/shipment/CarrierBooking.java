package com.architecture.capstone.domain.shipment;

import java.util.Objects;

/** Immutable Value Object: the line-haul carrier's answer to our pickup request (translated by the ACL adapter). */
public record CarrierBooking(String carrierCode, String carrierReference, CarrierBookingStatus status, String message) {

    public CarrierBooking {
        Objects.requireNonNull(status, "carrier booking status is required");
        if (status == CarrierBookingStatus.CONFIRMED
                && (carrierCode == null || carrierCode.isBlank() || carrierReference == null || carrierReference.isBlank())) {
            throw new IllegalArgumentException("A confirmed carrier booking needs carrier code and reference");
        }
        message = message == null ? "" : message;
    }

    public static CarrierBooking confirmed(String carrierCode, String carrierReference) {
        return new CarrierBooking(carrierCode, carrierReference, CarrierBookingStatus.CONFIRMED, "Pickup confirmed");
    }

    public static CarrierBooking pending(String reason) {
        return new CarrierBooking(null, null, CarrierBookingStatus.PENDING_CONFIRMATION, reason);
    }

    public boolean isConfirmed() {
        return status == CarrierBookingStatus.CONFIRMED;
    }
}
