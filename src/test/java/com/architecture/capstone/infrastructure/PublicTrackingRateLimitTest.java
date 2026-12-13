package com.architecture.capstone.infrastructure;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/** STRIDE "Denial of Service" mitigation: the anonymous tracking endpoint is rate-limited (429 + Retry-After). */
@SpringBootTest(properties = {
        "resilience4j.ratelimiter.instances.publicTracking.limit-for-period=3",
        "resilience4j.ratelimiter.instances.publicTracking.limit-refresh-period=60s"})
@AutoConfigureMockMvc
class PublicTrackingRateLimitTest {

    @Autowired
    MockMvc mvc;

    @Test
    void fourth_request_within_the_window_is_rejected_with_429() throws Exception {
        for (int i = 0; i < 3; i++) {
            mvc.perform(get("/api/v1/tracking/SLP23456789AB")).andExpect(status().isNotFound());
        }
        mvc.perform(get("/api/v1/tracking/SLP23456789AB"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "1"))
                .andExpect(jsonPath("$.title").value("Too many requests"));
    }
}
