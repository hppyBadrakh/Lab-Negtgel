package com.architecture.capstone.infrastructure.carrier;

/** The third-party carrier's response model. {@code state} is "ACCEPTED" or "REJECTED". */
public record ExternalPickupResponse(String state, String carrierCode, String pickupConfirmationNo, String remark) {
}
