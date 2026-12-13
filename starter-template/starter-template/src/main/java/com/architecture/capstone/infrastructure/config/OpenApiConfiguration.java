package com.architecture.capstone.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    OpenAPI logisticsOpenApi() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("basicAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")
                                .description("Demo users: shipper / hub-operator / ops")))
                .info(new Info()
                        .title("Smart Logistics & Parcel Freight - Shipment Management API")
                        .version("1.0.0")
                        .description("""
                                Core bounded context of the Smart Logistics platform: create shipments, add parcels, \
                                get itemised rate quotes, book carrier pickups (circuit-breaker protected), record hub \
                                scans and offer rate-limited public tracking. Errors use RFC 9457 Problem Details.""")
                        .license(new License().name("Course project - ICSI304, National University of Mongolia")))
                .addTagsItem(new Tag().name("Shipments").description("Shipment lifecycle (shipper & operations)"))
                .addTagsItem(new Tag().name("Quotes").description("Itemised rate quotes"))
                .addTagsItem(new Tag().name("Public Tracking").description("Anonymous, rate-limited tracking"));
    }
}
