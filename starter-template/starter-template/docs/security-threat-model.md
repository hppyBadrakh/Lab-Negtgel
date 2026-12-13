# STRIDE Threat Model: Shipment Service

> Scope: the Shipment Service container (C4 L2) with its database, its outbound carrier integration and the
> async event side-channel. Method: STRIDE per element of the data-flow diagram below.
> Legend: ✅ implemented and tested in this repository · 🟡 partially / by configuration · 🔲 planned (residual risk).

## 1. Data-Flow Diagram with Trust Boundaries

```mermaid
graph LR
    subgraph internet["Untrusted: Internet"]
        Anon["Anonymous recipient"]
        Shipper["Shipper (authenticated)"]
        Scanner["Hub scanner (authenticated)"]
    end
    subgraph dmz["Trust boundary 1: Ingress / TLS (planned gateway)"]
        GW["Ingress / API Gateway"]
    end
    subgraph svc["Trust boundary 2: Shipment Service container (non-root)"]
        API["REST adapters<br/>+ Spring Security filter chain"]
        CORE["Application + Domain"]
        BUS["Async event side-channel"]
    end
    subgraph data["Trust boundary 3: Private data network"]
        DB[("Shipment DB")]
    end
    subgraph partner["Trust boundary 4: Third party"]
        CAR["Carrier API"]
    end

    Anon -->|"GET /tracking/{tn}"| GW
    Shipper -->|"POST/GET /shipments"| GW
    Scanner -->|"POST /tracking-events"| GW
    GW --> API --> CORE
    CORE -->|"JDBC"| DB
    CORE -->|"HTTPS"| CAR
    CORE --> BUS
```

## 2. Threats and Mitigations

| # | STRIDE | Element / flow | Threat (concrete) | Mitigation | Status |
|---|---|---|---|---|---|
| S1 | **Spoofing** | Shipment API | Attacker calls `POST /shipments` or `/booking` pretending to be a shipper | Spring Security: every `/api/v1/shipments/**` call needs authentication (HTTP Basic, BCrypt-hashed credentials) | ✅ `ApiSecurityTest` |
| S2 | Spoofing | Scan API | Fake scanner submits `DELIVERED` to hide theft of a parcel | `POST /tracking-events` restricted to role `HUB_OPERATOR`; shippers get 403 | ✅ `ApiSecurityTest.roles_are_enforced_per_operation` |
| S3 | Spoofing | Carrier responses | DNS hijack returns forged "ACCEPTED" confirmations | TLS with certificate validation to carrier; mTLS / signed responses | 🔲 (simulated client today) |
| T1 | **Tampering** | Request payloads | Negative weights, 10 m boxes or script in address fields to manipulate price or labels | Two validation layers: Bean Validation on DTOs (400) **and** self-validating value objects (`Weight`, `Dimensions`, `Address`, `TrackingNumber`); JSON-only API, no HTML rendering | ✅ `ShipmentApiContractTest.invalid_payloads_return_400...`, `ValueObjectTest` |
| T2 | Tampering | Shipment state | Concurrent writers overwrite each other (lost update, e.g. cancel overwrites DELIVERED) | Optimistic locking (`@Version`), 409 on conflict | ✅ `ShipmentPersistenceAdapterTest` |
| T3 | Tampering | Price | Client sends its own price at booking | Price is **never** accepted from the client: computed server-side by `PricingStrategyFactory`; stale quotes rejected by the aggregate | ✅ `ShipmentTest.a_stale_quote_is_rejected` |
| T4 | Tampering | DB schema | Hibernate auto-DDL alters production tables | `ddl-auto: validate`; schema only via reviewed Flyway migrations | ✅ |
| R1 | **Repudiation** | Lifecycle changes | Hub operator denies having marked a parcel delivered; shipper denies cancelling | Every state change emits an immutable domain event with `eventId` + timestamp, captured by the audit listener | 🟡 in-memory `AuditTrail` (lost on restart) -> 🔲 append-only audit store with acting user id |
| I1 | **Information disclosure** | Public tracking | Anyone with a tracking number learns the recipient's home address or the price | `PublicTrackingView` exposes only status, destination city/country and checkpoints; no street, postal code, parcel contents or price | ✅ `ShipmentApiContractTest` (`$.recipient` doesn't exist), `ShipmentApplicationServiceTest` |
| I2 | Information disclosure | Public tracking | Enumerating tracking numbers to harvest shipments | 10 random symbols from a 32-char alphabet (~1.1 x 10^15 space) generated with `SecureRandom`; malformed and unknown numbers get the **same** 404; rate limit (D1) | ✅ `ValueObjectTest`, `ShipmentApplicationServiceTest` |
| I3 | Information disclosure | Error responses | Stack traces / SQL in error bodies reveal internals | RFC 9457 `ProblemDetail` with curated messages; `server.error.include-stacktrace: never` | ✅ |
| I4 | Information disclosure | Shipment API | **IDOR**: shipper A reads shipper B's shipment by UUID | UUIDv4 ids are unguessable, but **no ownership check yet** | 🔲 **Top residual risk**: add `shipperId` to the aggregate and check owner in use cases |
| I5 | Information disclosure | Secrets | Passwords committed to Git | Credentials are read from env vars (`SHIPPER_PASSWORD`, `DB_PASSWORD`...); repository defaults are dev-only | 🟡 |
| D1 | **Denial of service** | Public tracking | Bot flood exhausts DB connections | Resilience4j `publicTracking` rate limiter: 20 req/s, immediate 429 + `Retry-After` | ✅ `PublicTrackingRateLimitTest` |
| D2 | Denial of service | Carrier dependency | Slow carrier exhausts request threads (cascading failure) | Circuit breaker `carrierGateway` with slow-call detection; remote call outside DB tx | ✅ `CarrierCircuitBreakerTest` |
| D3 | Denial of service | Payload size | Huge parcel arrays consume memory | `@Size(max = 20)` on parcel lists + aggregate limit of 20 parcels; field length limits | ✅ |
| D4 | Denial of service | Async side-channel | Event flood fills the executor queue | Bounded pool (2-4 threads, queue 500) | 🟡 rejected events are lost -> 🔲 outbox/broker |
| E1 | **Elevation of privilege** | Role boundaries | Shipper calls operator-only endpoints or actuator internals | URL- and method-based rules; `/actuator/**` (except health/info) requires `OPS`; default `denyAll()` for unknown routes | ✅ `ApiSecurityTest` |
| E2 | Elevation of privilege | Container | Exploited RCE gains root on the host | Multi-stage image, JRE only (no build tools), runs as **non-root UID 1001** | ✅ `Dockerfile` |
| E3 | Elevation of privilege | Supply chain | Vulnerable dependency (e.g. Jackson, Tomcat CVE) | Spring Boot BOM keeps versions current | 🔲 add OWASP Dependency-Check / Trivy scan stage to CI |

## 3. Residual Risks (ranked)
1. **I4 - no per-shipper ownership check (IDOR).** Mitigated only by unguessable UUIDs. Fix: `ShipperId` value
   object on `Shipment`, populated from the authenticated principal and enforced in `ShipmentApplicationService`.
2. **S1/E1 - HTTP Basic with in-memory users** is a spike simplification. Production: OAuth2/OIDC (Keycloak or a
   cloud IdP) at the gateway plus a Spring Security resource server validating JWT scopes.
3. **R1 - audit trail not durable.** Needs an append-only store and the acting user id inside events.
4. **E3 - no automated dependency scanning** in the pipeline yet.
5. **Transport security** is delegated to the ingress (TLS termination). The service itself speaks plain HTTP
   inside the cluster.
