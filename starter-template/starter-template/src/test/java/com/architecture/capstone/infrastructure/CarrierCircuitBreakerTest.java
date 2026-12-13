package com.architecture.capstone.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.architecture.capstone.domain.ShipmentFixtures;
import com.architecture.capstone.domain.port.CarrierGatewayPort;
import com.architecture.capstone.domain.port.PickupRequest;
import com.architecture.capstone.domain.shipment.CarrierBooking;
import com.architecture.capstone.domain.shipment.CarrierBookingStatus;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.infrastructure.carrier.CarrierApiException;
import com.architecture.capstone.infrastructure.carrier.ExternalCarrierApiClient;
import com.architecture.capstone.infrastructure.carrier.ExternalPickupResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Executable version of the ISO 25010 fault-tolerance scenario in docs/quality-scenario.md. */
@SpringBootTest
@AutoConfigureMockMvc
class CarrierCircuitBreakerTest {

    @MockitoBean
    ExternalCarrierApiClient carrierApi;
    @Autowired
    CarrierGatewayPort carrierGateway;
    @Autowired
    CircuitBreakerRegistry registry;
    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;

    CircuitBreaker breaker;

    @BeforeEach
    void resetBreaker() {
        breaker = registry.circuitBreaker("carrierGateway");
        breaker.reset();
        reset(carrierApi);
    }

    private static PickupRequest request() {
        return PickupRequest.of(ShipmentFixtures.draft(ServiceLevel.STANDARD).parcel(ShipmentFixtures.mediumBox()).build());
    }

    @Test
    void healthy_carrier_confirms_pickup_and_payload_is_translated_to_carrier_language() {
        when(carrierApi.createPickup(any())).thenReturn(new ExternalPickupResponse("ACCEPTED", "MNX", "MNX-777", "ok"));
        CarrierBooking booking = carrierGateway.requestPickup(request());
        assertThat(booking).isEqualTo(CarrierBooking.confirmed("MNX", "MNX-777"));
        verify(carrierApi).createPickup(org.mockito.ArgumentMatchers.argThat(p ->
                p.totalWeightGrams() == 4200 && p.productCode().equals("SVC_ROAD") && p.pieces() == 1));
    }

    @Test
    void breaker_opens_after_failure_threshold_and_short_circuits_into_fallback() {
        when(carrierApi.createPickup(any())).thenThrow(new CarrierApiException("HTTP 503"));

        // minimum-number-of-calls = 5, failure-rate-threshold = 50 %
        for (int i = 0; i < 5; i++) {
            assertThat(carrierGateway.requestPickup(request()).status()).isEqualTo(CarrierBookingStatus.PENDING_CONFIRMATION);
        }
        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.OPEN);

        long start = System.nanoTime();
        for (int i = 0; i < 100; i++) {
            assertThat(carrierGateway.requestPickup(request()).status()).isEqualTo(CarrierBookingStatus.PENDING_CONFIRMATION);
        }
        long avgMicros = (System.nanoTime() - start) / 100 / 1_000;

        verify(carrierApi, times(5)).createPickup(any()); // the 100 calls never reached the dead carrier
        assertThat(breaker.getMetrics().getNumberOfNotPermittedCalls()).isEqualTo(100);
        assertThat(avgMicros).as("fallback latency (µs)").isLessThan(5_000);
    }

    @Test
    @WithMockUser(roles = "SHIPPER")
    void booking_api_returns_200_with_pending_pickup_while_carrier_is_down() throws Exception {
        when(carrierApi.createPickup(any())).thenThrow(new CarrierApiException("HTTP 503"));
        String created = mvc.perform(post("/api/v1/shipments").contentType(MediaType.APPLICATION_JSON)
                        .content(ShipmentApiContractTest.CREATE_BODY))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = json.readTree(created).get("shipmentId").asText();

        mvc.perform(post("/api/v1/shipments/{id}/booking", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.carrierBooking.status").value("PENDING_CONFIRMATION"));
    }
}
