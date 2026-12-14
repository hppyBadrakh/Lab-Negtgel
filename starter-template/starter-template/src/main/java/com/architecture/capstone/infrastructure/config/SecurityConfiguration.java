package com.architecture.capstone.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/**
 * STRIDE mitigations for Spoofing and Elevation of Privilege (see docs/security-threat-model.md).
 *
 * <p>Role model:
 * <ul>
 *   <li>{@code SHIPPER} - creates, books and cancels shipments</li>
 *   <li>{@code HUB_OPERATOR} - records courier / hub scans (handheld scanners)</li>
 *   <li>{@code OPS} - operations staff: read shipments, actuator metrics</li>
 *   <li>anonymous - public tracking, quotes, API docs, health</li>
 * </ul>
 * HTTP Basic with BCrypt-hashed in-memory users is a deliberate spike simplification; production replaces it with
 * an OAuth2/OIDC resource server behind the API gateway (planned, see ADR-0001 consequences).
 */
@Configuration
@EnableConfigurationProperties(SecurityConfiguration.DemoUsers.class)
public class SecurityConfiguration {

    /** Credentials come from environment variables in any shared environment - never commit real passwords. */
    @ConfigurationProperties(prefix = "logistics.security")
    public record DemoUsers(String shipperPassword, String operatorPassword, String opsPassword) {
    }

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        http
                // Stateless JSON API: no cookies, no session -> CSRF tokens are not applicable.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/v1/tracking/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/quotes").permitAll()
                        .requestMatchers(HttpMethod.GET, "/").permitAll() // redirects to Swagger UI
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/error").permitAll()
                        .requestMatchers("/actuator/**").hasRole("OPS")
                        .requestMatchers(HttpMethod.POST, "/api/v1/shipments/*/tracking-events").hasRole("HUB_OPERATOR")
                        .requestMatchers(HttpMethod.GET, "/api/v1/shipments/**").hasAnyRole("SHIPPER", "OPS")
                        .requestMatchers("/api/v1/shipments/**").hasRole("SHIPPER")
                        .anyRequest().denyAll())
                .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder(); // BCrypt by default
    }

    @Bean
    UserDetailsService users(DemoUsers demo, PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
                User.withUsername("shipper").password(encoder.encode(demo.shipperPassword())).roles("SHIPPER").build(),
                User.withUsername("hub-operator").password(encoder.encode(demo.operatorPassword())).roles("HUB_OPERATOR").build(),
                User.withUsername("ops").password(encoder.encode(demo.opsPassword())).roles("OPS", "SHIPPER").build());
    }
}
