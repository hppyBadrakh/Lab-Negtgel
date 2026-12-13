package com.architecture.capstone.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Verifies the generated OpenAPI 3.0 contract and exports it to {@code docs/openapi/contract.json}
 * so the committed contract can never drift from the code (regenerated on every {@code mvn verify}).
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiContractTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;

    @Test
    void contract_is_openapi_3_0_and_documents_all_endpoints() throws Exception {
        String body = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode spec = json.readTree(body);

        assertThat(spec.get("openapi").asText()).startsWith("3.0");
        assertThat(spec.get("paths").fieldNames()).toIterable().contains(
                "/api/v1/shipments",
                "/api/v1/shipments/{shipmentId}",
                "/api/v1/shipments/{shipmentId}/parcels",
                "/api/v1/shipments/{shipmentId}/parcels/{parcelId}",
                "/api/v1/shipments/{shipmentId}/booking",
                "/api/v1/shipments/{shipmentId}/tracking-events",
                "/api/v1/shipments/{shipmentId}/cancellation",
                "/api/v1/quotes",
                "/api/v1/tracking/{trackingNumber}");
        assertThat(spec.at("/paths/~1api~1v1~1shipments/post/responses").fieldNames()).toIterable().contains("201", "400", "409");
        assertThat(spec.at("/paths/~1api~1v1~1shipments~1{shipmentId}~1parcels~1{parcelId}/delete/responses").has("204")).isTrue();

        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());

        Path docs = Path.of("docs");
        if (Files.isDirectory(docs)) {
            Path target = docs.resolve("openapi").resolve("contract.json");
            Files.createDirectories(target.getParent());
            // LF line endings regardless of OS so the CI drift check (git diff --exit-code) is stable
            String pretty = json.writerWithDefaultPrettyPrinter().writeValueAsString(spec).replace("\r\n", "\n");
            Files.writeString(target, pretty + "\n");
        }
    }
}
