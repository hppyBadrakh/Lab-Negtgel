package com.architecture.capstone.infrastructure.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Externalised business & simulation settings ({@code logistics.*} in application.yml). */
@ConfigurationProperties(prefix = "logistics")
public record LogisticsProperties(Pricing pricing, CarrierSimulation carrierSimulation) {

    public record Pricing(String currency, BigDecimal fuelSurchargePercent, BigDecimal crossBorderFee) {
    }

    /**
     * Behaviour of the simulated third-party carrier API, used to demonstrate the circuit breaker.
     * failureRate 0.0 = always healthy, 1.0 = always down.
     */
    public record CarrierSimulation(double failureRate, long latencyMs) {
    }
}
