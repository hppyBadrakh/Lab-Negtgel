package com.architecture.capstone.infrastructure.carrier;

/** Client for the external line-haul carrier's pickup API (would be an HTTP client in production). */
public interface ExternalCarrierApiClient {
    ExternalPickupResponse createPickup(ExternalPickupPayload payload);
}
