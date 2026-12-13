package com.architecture.capstone.domain.port;

import com.architecture.capstone.domain.shipment.CarrierBooking;

/**
 * Outbound port to the external line-haul carrier (Generic subdomain, behind an Anti-Corruption Layer).
 * Contract: implementations NEVER throw for carrier outages - they degrade to {@link CarrierBooking#pending(String)}.
 */
public interface CarrierGatewayPort {
    CarrierBooking requestPickup(PickupRequest request);
}
