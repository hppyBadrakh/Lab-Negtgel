package com.architecture.capstone.infrastructure.carrier;

import com.architecture.capstone.domain.port.CarrierGatewayPort;
import com.architecture.capstone.domain.port.PickupRequest;
import com.architecture.capstone.domain.shipment.Address;
import com.architecture.capstone.domain.shipment.CarrierBooking;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * GoF <b>Adapter</b> (structural) + DDD <b>Anti-Corruption Layer</b>: adapts the carrier's foreign API
 * ({@link ExternalCarrierApiClient}: grams, product codes, address lines, ACCEPTED/REJECTED strings) to the
 * domain port {@link CarrierGatewayPort} that speaks our ubiquitous language.
 *
 * <p>Resilience4j <b>Circuit Breaker</b> "carrierGateway": after the failure-rate threshold is crossed the breaker
 * OPENS and further calls are short-circuited straight into {@link #deferPickup} - no thread waits on a dead carrier.
 */
@Component
public class CarrierGatewayAdapter implements CarrierGatewayPort {

    static final String CIRCUIT_BREAKER = "carrierGateway";
    private static final Logger log = LoggerFactory.getLogger(CarrierGatewayAdapter.class);

    private final ExternalCarrierApiClient client;

    public CarrierGatewayAdapter(ExternalCarrierApiClient client) {
        this.client = client;
    }

    @Override
    @CircuitBreaker(name = CIRCUIT_BREAKER, fallbackMethod = "deferPickup")
    public CarrierBooking requestPickup(PickupRequest request) {
        ExternalPickupResponse response = client.createPickup(translate(request));
        if (!"ACCEPTED".equalsIgnoreCase(response.state())) {
            return CarrierBooking.pending("Carrier rejected pickup: " + response.remark());
        }
        return CarrierBooking.confirmed(response.carrierCode(), response.pickupConfirmationNo());
    }

    /** Fallback (also used while the breaker is OPEN): degrade instead of failing the customer's booking. */
    public CarrierBooking deferPickup(PickupRequest request, Throwable cause) {
        log.warn("Carrier pickup for {} deferred ({}: {})", request.trackingNumber(),
                cause.getClass().getSimpleName(), cause.getMessage());
        return CarrierBooking.pending("Carrier temporarily unavailable - pickup queued for automatic retry");
    }

    private static ExternalPickupPayload translate(PickupRequest r) {
        Address a = r.pickupAddress();
        return new ExternalPickupPayload(
                r.trackingNumber().value(),
                productCode(r.serviceLevel()),
                a.street() + ", " + a.postalCode() + " " + a.city(),
                a.countryCode(),
                r.parcelCount(),
                r.totalActualWeight().toGrams());
    }

    private static String productCode(ServiceLevel level) {
        return switch (level) {
            case STANDARD -> "SVC_ROAD";
            case EXPRESS -> "SVC_AIR_NXT";
            case FREIGHT -> "SVC_PALLET";
        };
    }
}
