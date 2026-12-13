package com.architecture.capstone.infrastructure.carrier;

import com.architecture.capstone.infrastructure.config.LogisticsProperties;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Stand-in for the real carrier HTTP API so the system runs without external accounts. Latency and failure rate
 * are configurable ({@code logistics.carrier-simulation.*}) to demonstrate the circuit breaker during the defense:
 * <pre>mvn spring-boot:run -Dspring-boot.run.arguments=--logistics.carrier-simulation.failure-rate=1.0</pre>
 */
@Component
public class SimulatedExternalCarrierApiClient implements ExternalCarrierApiClient {

    private static final Logger log = LoggerFactory.getLogger(SimulatedExternalCarrierApiClient.class);
    private final LogisticsProperties.CarrierSimulation settings;

    public SimulatedExternalCarrierApiClient(LogisticsProperties properties) {
        this.settings = properties.carrierSimulation();
    }

    @Override
    public ExternalPickupResponse createPickup(ExternalPickupPayload payload) {
        simulateLatency();
        if (ThreadLocalRandom.current().nextDouble() < settings.failureRate()) {
            log.warn("Simulated carrier outage for {}", payload.clientReference());
            throw new CarrierApiException("Carrier API returned HTTP 503 Service Unavailable");
        }
        String confirmation = "MNX-" + Long.toString(ThreadLocalRandom.current().nextLong(1L << 40), 36).toUpperCase();
        return new ExternalPickupResponse("ACCEPTED", "MNX", confirmation, "Pickup scheduled");
    }

    private void simulateLatency() {
        if (settings.latencyMs() <= 0) {
            return;
        }
        try {
            Thread.sleep(settings.latencyMs());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CarrierApiException("Interrupted while calling carrier");
        }
    }
}
