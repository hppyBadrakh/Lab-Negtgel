package com.architecture.capstone.infrastructure.carrier;

/**
 * The third-party carrier's request model (THEIR language: grams, product codes, one-line addresses).
 * It must never leak into the domain - the {@link CarrierGatewayAdapter} translates.
 */
public record ExternalPickupPayload(String clientReference, String productCode, String pickupAddressLine,
                                    String pickupCountryIso, int pieces, long totalWeightGrams) {
}
