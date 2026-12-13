package com.architecture.capstone.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.architecture.capstone.infrastructure.messaging.AuditTrail;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * MockMvc contract tests: full Spring context, real H2 + Flyway, real adapters. Verifies the HTTP contract
 * (status codes 200/201/204/400/404/409, Location header, RFC 9457 problem bodies) end-to-end.
 */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = {"SHIPPER", "HUB_OPERATOR"})
class ShipmentApiContractTest {

    static final String CREATE_BODY = """
            {
              "sender":    {"street": "Peace Avenue 17", "city": "Ulaanbaatar", "postalCode": "14200", "countryCode": "MN"},
              "recipient": {"street": "Central Street 5", "city": "Darkhan", "postalCode": "45000", "countryCode": "MN"},
              "serviceLevel": "STANDARD",
              "parcels": [ {"weightKg": 4.2, "lengthCm": 40, "widthCm": 30, "heightCm": 20, "description": "Books"} ]
            }
            """;

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    AuditTrail auditTrail;

    private ResultActions postJson(String uri, String body) throws Exception {
        return mvc.perform(post(uri).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private JsonNode createShipment() throws Exception {
        String response = postJson("/api/v1/shipments", CREATE_BODY)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(response);
    }

    private String scan(String type, String location) {
        return "{\"scanType\":\"" + type + "\",\"location\":\"" + location + "\"}";
    }

    @Test
    void POST_shipment_returns_201_with_location_header_and_draft_body() throws Exception {
        postJson("/api/v1/shipments", CREATE_BODY)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern(".*/api/v1/shipments/[0-9a-f-]{36}$")))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.trackingNumber").value(org.hamcrest.Matchers.matchesPattern("^SLP[2-9A-HJ-NP-Z]{10}$")))
                .andExpect(jsonPath("$.parcels", hasSize(1)))
                .andExpect(jsonPath("$.totalChargeableWeightKg").value(4.8));
    }

    @Test
    void GET_shipment_returns_200_and_unknown_id_returns_404_problem() throws Exception {
        String id = createShipment().get("shipmentId").asText();
        mvc.perform(get("/api/v1/shipments/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shipmentId").value(id));

        mvc.perform(get("/api/v1/shipments/{id}", "00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void invalid_payloads_return_400_with_field_errors() throws Exception {
        postJson("/api/v1/shipments", """
                {"sender": {"street": "", "city": "UB", "postalCode": "14200", "countryCode": "Mongolia"},
                 "recipient": {"street": "x", "city": "y", "postalCode": "45000", "countryCode": "MN"},
                 "serviceLevel": "STANDARD"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors['sender.street']").exists())
                .andExpect(jsonPath("$.errors['sender.countryCode']").exists());

        postJson("/api/v1/shipments", "{ not json").andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/shipments/{id}", "not-a-uuid")).andExpect(status().isBadRequest());
    }

    @Test
    void parcels_can_be_added_201_and_removed_204_while_draft() throws Exception {
        JsonNode created = createShipment();
        String id = created.get("shipmentId").asText();

        String afterAdd = postJson("/api/v1/shipments/" + id + "/parcels",
                "{\"weightKg\": 2, \"lengthCm\": 10, \"widthCm\": 10, \"heightCm\": 10}")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/shipments/" + id)))
                .andExpect(jsonPath("$.parcels", hasSize(2)))
                .andReturn().getResponse().getContentAsString();
        String parcelId = json.readTree(afterAdd).get("parcels").get(1).get("parcelId").asText();

        mvc.perform(delete("/api/v1/shipments/{id}/parcels/{parcelId}", id, parcelId))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/shipments/{id}/parcels/{parcelId}", id, parcelId))
                .andExpect(status().isNotFound());
    }

    @Test
    void business_rule_violations_return_409() throws Exception {
        String id = createShipment().get("shipmentId").asText();
        // 40 kg exceeds the 31.5 kg parcel-network limit
        postJson("/api/v1/shipments/" + id + "/parcels", "{\"weightKg\": 40, \"lengthCm\": 50, \"widthCm\": 50, \"heightCm\": 50}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Business rule violated"));
        // cannot record a pickup for an unbooked draft
        postJson("/api/v1/shipments/" + id + "/tracking-events", scan("PICKED_UP", "Ulaanbaatar"))
                .andExpect(status().isConflict());
    }

    @Test
    void full_lifecycle_book_track_deliver_and_late_cancellation_conflict() throws Exception {
        JsonNode created = createShipment();
        String id = created.get("shipmentId").asText();
        String trackingNumber = created.get("trackingNumber").asText();

        postJson("/api/v1/shipments/" + id + "/booking", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.bookedPrice.amount").value(12105.00)) // 10 760 + 12.5 % fuel
                .andExpect(jsonPath("$.bookedPrice.currency").value("MNT"))
                .andExpect(jsonPath("$.carrierBooking.status").value("CONFIRMED"));

        postJson("/api/v1/shipments/" + id + "/booking", "").andExpect(status().isConflict());
        postJson("/api/v1/shipments/" + id + "/tracking-events", scan("PICKED_UP", "Ulaanbaatar")).andExpect(status().isOk());
        postJson("/api/v1/shipments/" + id + "/cancellation", "{\"reason\": \"too late\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("IN_TRANSIT")));
        postJson("/api/v1/shipments/" + id + "/tracking-events", scan("OUT_FOR_DELIVERY", "Darkhan Depot")).andExpect(status().isOk());
        postJson("/api/v1/shipments/" + id + "/tracking-events", scan("DELIVERED", "Darkhan"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.trackingHistory", hasSize(3)));

        mvc.perform(get("/api/v1/tracking/{tn}", trackingNumber))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.destinationCity").value("Darkhan"))
                .andExpect(jsonPath("$.recipient").doesNotExist())
                .andExpect(jsonPath("$.bookedPrice").doesNotExist());
    }

    @Test
    void cancellation_before_pickup_returns_200_and_requires_a_reason() throws Exception {
        String id = createShipment().get("shipmentId").asText();
        postJson("/api/v1/shipments/" + id + "/cancellation", "{\"reason\": \"\"}").andExpect(status().isBadRequest());
        postJson("/api/v1/shipments/" + id + "/cancellation", "{\"reason\": \"Ordered twice\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationReason").value("Ordered twice"));
    }

    @Test
    void public_tracking_returns_404_for_unknown_or_malformed_numbers() throws Exception {
        mvc.perform(get("/api/v1/tracking/{tn}", "SLP23456789AB")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/tracking/{tn}", "DROP TABLE")).andExpect(status().isNotFound());
    }

    @Test
    void quote_endpoint_returns_itemised_price_with_customs_line_for_cross_border() throws Exception {
        postJson("/api/v1/quotes", """
                {"serviceLevel": "STANDARD", "originCountry": "MN", "destinationCountry": "CN",
                 "parcels": [ {"weightKg": 4.2, "lengthCm": 40, "widthCm": 30, "heightCm": 20} ]}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[*].code").value(org.hamcrest.Matchers.contains("BASE", "WEIGHT", "FUEL", "CUSTOMS")))
                .andExpect(jsonPath("$.total").value(37105.00)); // 12 105 + 25 000

        postJson("/api/v1/quotes", "{\"serviceLevel\": \"STANDARD\", \"originCountry\": \"MN\", \"destinationCountry\": \"MN\", \"parcels\": []}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void domain_events_reach_the_async_side_channel_on_a_worker_thread() throws Exception {
        JsonNode created = createShipment();
        String trackingNumber = created.get("trackingNumber").asText();
        postJson("/api/v1/shipments/" + created.get("shipmentId").asText() + "/booking", "").andExpect(status().isOk());

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(auditTrail.entries())
                        .filteredOn(e -> e.trackingNumber().equals(trackingNumber))
                        .extracting(AuditTrail.Entry::eventType)
                        .containsExactlyInAnyOrder("ShipmentBookedEvent", "CarrierPickupRequestedEvent"));
        assertThat(auditTrail.entries())
                .filteredOn(e -> e.trackingNumber().equals(trackingNumber))
                .allSatisfy(e -> assertThat(e.thread()).startsWith("domain-events-"));
    }
}
