package com.architecture.capstone.application.view;

import com.architecture.capstone.domain.shipment.CarrierBookingStatus;

public record CarrierBookingView(CarrierBookingStatus status, String carrierCode, String carrierReference, String message) {
}
