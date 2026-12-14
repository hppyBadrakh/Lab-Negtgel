package com.architecture.capstone.infrastructure;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** STRIDE Spoofing / Elevation-of-Privilege mitigations: authentication and role-based authorisation. */
@SpringBootTest
@AutoConfigureMockMvc
class ApiSecurityTest {

    @Autowired
    MockMvc mvc;

    @Test
    void anonymous_callers_cannot_touch_shipments_but_can_use_public_endpoints() throws Exception {
        mvc.perform(post("/api/v1/shipments").contentType(MediaType.APPLICATION_JSON).content(ShipmentApiContractTest.CREATE_BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/tracking/SLP23456789AB")).andExpect(status().isNotFound());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
        // The bare host sends browsers to the API docs (anonymous or logged in), never a 403 page.
        mvc.perform(get("/")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/").with(httpBasic("shipper", "shipper-dev"))).andExpect(status().is3xxRedirection());
    }

    @Test
    void wrong_password_is_rejected() throws Exception {
        mvc.perform(post("/api/v1/shipments").with(httpBasic("shipper", "wrong"))
                        .contentType(MediaType.APPLICATION_JSON).content(ShipmentApiContractTest.CREATE_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roles_are_enforced_per_operation() throws Exception {
        mvc.perform(post("/api/v1/shipments").with(httpBasic("shipper", "shipper-dev"))
                        .contentType(MediaType.APPLICATION_JSON).content(ShipmentApiContractTest.CREATE_BODY))
                .andExpect(status().isCreated());
        // a hub operator may scan but not create shipments ...
        mvc.perform(post("/api/v1/shipments").with(httpBasic("hub-operator", "operator-dev"))
                        .contentType(MediaType.APPLICATION_JSON).content(ShipmentApiContractTest.CREATE_BODY))
                .andExpect(status().isForbidden());
        // ... and a shipper may not forge scans (e.g. fake a DELIVERED event)
        mvc.perform(post("/api/v1/shipments/00000000-0000-0000-0000-000000000000/tracking-events")
                        .with(httpBasic("shipper", "shipper-dev"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"scanType\":\"DELIVERED\",\"location\":\"x\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/actuator/metrics").with(httpBasic("ops", "ops-dev"))).andExpect(status().isOk());
    }
}
