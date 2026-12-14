# arc42 Architecture Documentation: Smart Logistics & Parcel Freight - Shipment Management

> **Course:** ICSI304 - Software Architecture & Design (Winter 2026/2027)
> **Author / Student Name:** Khurel-Ochir Badrakh
> **Student ID:** 24b1num2302
> **Assigned Domain:** Smart Logistics & Parcel Freight

---

## 1. Introduction and Goals

### 1.1 Requirements Overview
- **Core business goal:** Let shippers book parcel and freight shipments at a transparent, itemised price, hand
  them to a subcontracted line-haul carrier for pickup, and give every recipient reliable real-time tracking. The
  Shipment Management context is the system of record for each shipment's lifecycle, from draft to delivery,
  return or cancellation.
- **Primary use cases:**
  1. *Shipper gets an instant rate quote* for a set of parcels, a service level (STANDARD / EXPRESS / FREIGHT) and
     a lane (domestic or cross-border).
  2. *Shipper creates a draft shipment, adds/removes parcels, and books it.* Booking freezes the parcels, fixes
     the price and requests a carrier pickup.
  3. *Hub operators and couriers record scans* (pickup, hub arrival/departure, out for delivery, delivered, failed
     attempt). The system enforces the lifecycle and returns the shipment to the sender after 3 failed attempts.
  4. *Recipient tracks a shipment anonymously* by tracking number.
  5. *Shipper cancels* a shipment that has not been picked up yet.
- **Functional scope of this spike:** one bounded context (Shipment Management) including the Rating module.
  Billing, notification delivery and hub routing are represented by events and stubs (see `docs/contexts.md`).

### 1.2 Quality Goals
| Priority | Quality Attribute (ISO 25010) | Target Metric / Motivation |
|:---:|---|---|
| **1** | **Reliability - Fault tolerance** | A third-party carrier outage at peak must not fail bookings: 100% of bookings return 200 in degraded mode, short-circuited calls < 5 ms ([quality-scenario.md](../quality-scenario.md)). |
| **2** | **Security - Confidentiality & Availability** | Anonymous tracking reveals no PII or price; anonymous floods are cut at 20 req/s per instance (429); only hub operators can record scans. |
| **3** | **Maintainability - Modifiability & Testability** | Core rules have zero framework dependencies (ArchUnit-enforced); a new surcharge or service level touches 1-2 classes; domain tests run in < 1 s without Spring. |
| 4 | Performance efficiency - Time behaviour | Public tracking p99 < 300 ms at 200 req/s; no DB transaction spans a network call. |
| 5 | Compatibility - Interoperability | Versioned REST API (`/api/v1`) with an exported, CI-drift-checked OpenAPI 3.0 contract. |

### 1.3 Stakeholders
| Role | Expectation |
|---|---|
| Shipper (merchant) | Correct price up front; booking never "fails" because of a partner |
| Recipient | Accurate tracking, privacy of their address |
| Hub operations | Fast, simple scan API; clear errors on out-of-order scans |
| Finance | Fuel surcharge and customs fee configurable without code changes; events for invoicing |
| Developer / maintainer | Business rules in one place, fast tests, enforceable architecture |
| Course instructor | All 6 pillars traceable from documentation to code and tests |

---

## 2. Constraints
| Constraint | Consequence |
|---|---|
| Java 21, Spring Boot 3.x, Maven, Resilience4j, springdoc, ArchUnit (course mandate) | Technology stack fixed; Spring Boot 3.5.16 chosen (supports JDK 21 and 25) |
| Hexagonal style with a pure domain (course mandate) | Separate persistence model + mapping ([ADR-0001](../adr/0001-architectural-style.md)) |
| CI pipeline, Docker multi-stage build (course mandate) | GitHub Actions `capstone-ci.yml` (`.gitlab-ci.yml` kept as the handout's reference file, not run), `Dockerfile` |
| One developer, 6 weeks | Modular monolith instead of microservices; external systems simulated |
| Must run on a student laptop without Docker | H2 default profile; PostgreSQL via `postgres` profile / `docker compose` |

---

## 3. Context and Scope

### 3.1 Business Context
```mermaid
graph TD
    Shipper["Shipper"] -->|"quote, create, add parcels, book, cancel"| System["Shipment Service<br/>(Smart Logistics Platform)"]
    Recipient["Recipient"] -->|"track by tracking number"| System
    HubOp["Hub Operator / Courier"] -->|"scan events"| System
    System -->|"pickup request (shipment, weight, address)"| Carrier["Line-haul Carrier API (MNX)"]
    Carrier -->|"pickup confirmation / rejection"| System
    System -->|"domain events: booked, out for delivery, delivered..."| Notification["Customer Notification (SMS/e-mail)"]
    System -.->|"ShipmentBooked / Cancelled (planned)"| Billing["Billing & Invoicing"]
```

| Partner | Input to system | Output from system |
|---|---|---|
| Shipper | addresses, parcels (weight, dimensions), service level, cancel reason | shipment with tracking number, itemised price, carrier pickup status |
| Recipient | tracking number | status, destination city, checkpoint history (no PII) |
| Hub operator | scan type, location, timestamp | updated lifecycle state or 409 on illegal / out-of-order scan |
| Carrier API | pickup confirmation number / rejection | pickup request in carrier format (grams, product code) |
| Notification / Billing | - | domain events (async) |

### 3.2 Technical Context
| Channel | Protocol / format | Notes |
|---|---|---|
| Clients -> Shipment Service | HTTPS -> HTTP/1.1 JSON, RFC 9457 problem details | `/api/v1/**`, OpenAPI 3.0 at `/v3/api-docs`, UI at `/swagger-ui.html`; HTTP Basic (spike) |
| Shipment Service -> DB | JDBC (PostgreSQL 16 / H2) | private network, Flyway-managed schema |
| Shipment Service -> Carrier | HTTPS JSON (simulated client) | Resilience4j circuit breaker `carrierGateway` |
| Shipment Service -> listeners | in-process Spring events, `@Async` pool `domain-events-*` | replaceable by Kafka adapter |
| Ops -> Shipment Service | Actuator `/actuator/health`, `/actuator/circuitbreakers`, `/actuator/metrics` | health public, rest requires `OPS` |

---

## 4. Solution Strategy

| Goal / problem | Strategy | Details |
|---|---|---|
| Rules scattered, anemic model | **DDD tactical design:** `Shipment` aggregate root enforcing all invariants; immutable value-object **records**; sealed domain events | `domain.shipment` |
| Keep the core independent of volatile tech | **Hexagonal architecture** with inbound/outbound ports; framework-free application layer wired in a composition root; **ArchUnit fitness functions** | [ADR-0001](../adr/0001-architectural-style.md) |
| Prices vary by product and change monthly | **GoF Strategy** (tariff per service level) + **Decorator** (fuel, customs surcharges) assembled by a **Factory**; parameters externalised | `domain.pricing` |
| Complex aggregate construction | **GoF Builder** (`Shipment.builder()`), which routes initial parcels through invariants | `Shipment.Builder` |
| Foreign carrier model | **GoF Adapter / DDD Anti-Corruption Layer** | `CarrierGatewayAdapter` |
| Carrier outages cascade | **Circuit breaker + graceful degradation** (pending pickup); no remote call inside DB transactions | [ADR-0003](../adr/0003-resilience-strategy.md) |
| Data coupling, lost updates | **Database per context**, Flyway, separate persistence model, **optimistic locking** | [ADR-0002](../adr/0002-data-isolation.md) |
| Side effects slow down requests | **Async event side-channel** (GoF Observer via Spring events + `@Async`) | `infrastructure.messaging` |
| Anonymous abuse, privacy | **Rate limiter**, PII-minimised projection, role-based authorisation | [security-threat-model.md](../security-threat-model.md) |
| Reproducible delivery | Multi-stage Docker image (non-root), GitHub Actions pipeline with tests, ArchUnit stage, OpenAPI drift check and image build | `Dockerfile`, `capstone-ci.yml` |

---

## 5. Building Block View

### 5.1 Level 1 - Whitebox Shipment Service
```mermaid
graph TD
    subgraph "Infrastructure: Primary Adapters"
        Controller["ShipmentRestController<br/>QuoteRestController<br/>PublicTrackingController"]
        Advice["GlobalExceptionHandler"]
    end

    subgraph "Application Layer (framework-free)"
        PortIn["Inbound Ports<br/>ManageShipmentUseCase / TrackShipmentUseCase / QuoteRateUseCase"]
        Service["ShipmentApplicationService<br/>QuoteApplicationService"]
    end

    subgraph "Domain Layer (Pure Java 21)"
        Aggregate["Shipment (Aggregate Root)"]
        VO["Value Objects: Weight, Dimensions, Address,<br/>Money, TrackingNumber, Parcel, CarrierBooking"]
        Pricing["Pricing: Strategy + Decorator + Factory"]
        PortOut["Outbound Ports<br/>ShipmentRepositoryPort / CarrierGatewayPort / DomainEventPublisherPort"]
    end

    subgraph "Infrastructure: Secondary Adapters"
        AdapterDB["JpaShipmentRepositoryAdapter"]
        AdapterExt["CarrierGatewayAdapter (@CircuitBreaker)"]
        AdapterEvt["SpringDomainEventPublisherAdapter + @Async listeners"]
    end

    Controller --> PortIn
    PortIn -.->|implemented by| Service
    Service --> Aggregate
    Service --> Pricing
    Service --> PortOut
    Aggregate --> VO
    AdapterDB -.->|Implements| PortOut
    AdapterExt -.->|Implements| PortOut
    AdapterEvt -.->|Implements| PortOut
```

| Building block | Responsibility | Key classes |
|---|---|---|
| Domain - shipment | Lifecycle invariants, events | `Shipment`, `Parcel`, `TrackingEvent`, `ShipmentStatus`, `event.*` |
| Domain - pricing | Tariffs and surcharges | `PricingStrategy`, `Standard/Express/FreightRateStrategy`, `FuelSurchargeDecorator`, `CrossBorderSurchargeDecorator`, `PricingStrategyFactory` |
| Domain - ports | Contracts the core needs from the outside | `ShipmentRepositoryPort`, `CarrierGatewayPort`, `DomainEventPublisherPort` |
| Application | Load -> execute -> save -> publish -> map | `ShipmentApplicationService`, `QuoteApplicationService`, `ShipmentMapper` |
| Presentation | HTTP, validation, problem details, security | controllers, `dto.*`, `GlobalExceptionHandler`, `SecurityConfiguration` |
| Persistence | Relational mapping, optimistic lock | `ShipmentJpaEntity`, `ShipmentPersistenceMapper`, `JpaShipmentRepositoryAdapter`, Flyway `V1__...sql` |
| Carrier | ACL + circuit breaker | `CarrierGatewayAdapter`, `ExternalCarrierApiClient`, `SimulatedExternalCarrierApiClient` |
| Messaging | Async side-channel | `SpringDomainEventPublisherAdapter`, `ShipmentEventListeners`, `AuditTrail` |

### 5.2 Level 2 - Components
See the C4 Level 3 diagram: [`docs/c4/l3-component.mmd`](../c4/l3-component.mmd).

### 5.3 GoF Pattern Map
| Pattern | Category | Where | Why here |
|---|---|---|---|
| **Builder** | Creational | `Shipment.Builder` | Many required value objects + optional parcels; initial parcels still pass `addParcel` invariants |
| **Factory** | Creational | `PricingStrategyFactory` | One place decides tariff + decorator order (order changes the price, see `PricingStrategyTest.decorators_compose...`) |
| **Strategy** | Behavioural | `PricingStrategy` + 3 tariffs | Tariff algorithm varies per service level and is swapped at runtime |
| **Decorator** | Structural | `FuelSurchargeDecorator`, `CrossBorderSurchargeDecorator` | Surcharges stack without modifying tariffs (Open/Closed) |
| **Adapter** | Structural | `CarrierGatewayAdapter`, `JpaShipmentRepositoryAdapter` | Foreign interfaces (carrier API, JPA) adapted to domain ports |
| Observer | Behavioural | Spring events -> `ShipmentEventListeners` | Decoupled reaction to domain events |
| Memento (variant) | Behavioural | `Shipment.Snapshot` / `restore` | Persist state without exposing setters |

---

## 6. Runtime View

### 6.1 Book a shipment, carrier healthy
```mermaid
sequenceDiagram
    autonumber
    actor Shipper
    participant C as ShipmentRestController
    participant S as ShipmentApplicationService
    participant R as JpaShipmentRepositoryAdapter
    participant F as PricingStrategyFactory
    participant A as Shipment (Aggregate)
    participant G as CarrierGatewayAdapter (CB CLOSED)
    participant P as DomainEventPublisher
    participant L as @Async Listeners

    Shipper->>C: POST /api/v1/shipments/{id}/booking
    C->>S: bookShipment(id)
    S->>R: findById(id) [short read tx]
    R-->>S: Shipment (version n)
    S->>F: forServiceLevel(EXPRESS).quote(ctx)
    F-->>S: RateQuote (base + weight + handling + fuel [+ customs])
    S->>A: book(quote, now)
    A-->>S: BOOKED + ShipmentBookedEvent
    S->>G: requestPickup(PickupRequest) [no DB tx open]
    G-->>S: CarrierBooking CONFIRMED
    S->>A: assignCarrier(booking)
    S->>R: save(shipment) [write tx, version check n -> n+1]
    S->>P: publish(pullDomainEvents())
    P--)L: ShipmentBookedEvent, CarrierPickupRequestedEvent
    S-->>C: ShipmentView
    C-->>Shipper: 200 OK {status: BOOKED, carrierBooking: CONFIRMED}
```

### 6.2 Book a shipment, carrier down (breaker OPEN)
```mermaid
sequenceDiagram
    autonumber
    participant S as ShipmentApplicationService
    participant G as CarrierGatewayAdapter
    participant CB as CircuitBreaker carrierGateway
    participant X as Carrier API

    Note over CB: after 5 calls with >= 50% failures -> OPEN (15 s)
    S->>G: requestPickup(req)
    G->>CB: permit?
    CB-->>G: CallNotPermittedException (no network I/O)
    G->>G: deferPickup(req, ex)
    G-->>S: CarrierBooking PENDING_CONFIRMATION (< 5 ms)
    Note over S: booking still succeeds -> 200 OK
    Note over CB,X: after 15 s HALF_OPEN: 3 probe calls reach X; success -> CLOSED
```

### 6.3 Concurrent modification (optimistic lock)
```mermaid
sequenceDiagram
    actor Shipper
    actor Hub as Hub Operator
    participant API as Shipment Service
    participant DB as Shipment DB
    Shipper->>API: POST /{id}/cancellation (loaded v3)
    Hub->>API: POST /{id}/tracking-events PICKED_UP (loaded v3)
    API->>DB: save scan: v3 == v3 -> commit v4
    API-->>Hub: 200 IN_TRANSIT
    API->>DB: save cancel: v3 != v4
    API-->>Shipper: 409 Concurrent modification - reload and retry
    Note over Shipper: on retry the aggregate itself answers 409 "Cannot cancel ... IN_TRANSIT"
```

---

## 7. Deployment View

```mermaid
graph TD
    Client["Browser / Mobile / Hub scanner"] -->|"HTTPS:443"| Ingress["Ingress / Reverse proxy (TLS termination)"]
    subgraph host["Docker host / Kubernetes node"]
        Ingress -->|"HTTP:8080"| Container["shipment-service container<br/>eclipse-temurin:21-jre, UID 1001<br/>layered Spring Boot jar"]
        Container -->|"JDBC:5432 (internal network only)"| Postgres[("shipment-db<br/>postgres:16-alpine<br/>volume shipment-db-data")]
    end
    Container -->|"HTTPS"| Carrier["Carrier API (external)"]
    CI["GitHub Actions: verify -> ArchUnit -> drift check -> docker build"] -->|"image :sha (push planned)"| Registry["Container registry (e.g. GHCR)"]
    Registry -->|"pull"| Container
```

| Environment | How | Database | Notes |
|---|---|---|---|
| Developer laptop | `./mvnw spring-boot:run` | H2 in-memory (Flyway) | zero setup |
| Local prod-like | `docker compose up --build` | PostgreSQL 16, private network | `SPRING_PROFILES_ACTIVE=postgres` |
| CI | GitHub Actions `ubuntu-latest`, Temurin JDK 21 | H2 | tests, ArchUnit, OpenAPI drift check, Docker image build |

The image is built in **two stages**: Maven + JDK build and test, then a JRE-only runtime with extracted jar layers
(dependencies are cached separately from application classes) running as a **non-root** user with
container-aware heap sizing (`MaxRAMPercentage=75`).

---

## 8. Cross-Cutting Concepts

- **Domain model and invariants.** All lifecycle rules live in `Shipment`. Value objects validate themselves in
  record compact constructors, so an invalid `Weight`, `Address` or `TrackingNumber` cannot exist.
- **Exception handling.** `GlobalExceptionHandler` returns RFC 9457 `ProblemDetail` with a stable `type` URI:
  `400` for bean-validation and value-object errors (with per-field `errors` map), malformed JSON and bad UUIDs;
  `404` for unknown shipments or parcels; `409` for `DomainException` (business rule / illegal transition) and
  optimistic-lock conflicts; `429` with `Retry-After` for rate limiting. Stack traces are never returned.
- **Concurrency and consistency.** One aggregate per transaction with optimistic locking (`@Version`). Remote
  calls are made outside DB transactions. Cross-aggregate and cross-context consistency is eventual, via domain
  events.
- **Domain events and the async side-channel.** The aggregate records events, and the application service
  publishes them *after* a successful save. `@Async` listeners run on the bounded pool `domain-events-*`
  (2-4 threads, queue 500). Known gap: not durable (no outbox) - [ADR-0001](../adr/0001-architectural-style.md).
- **Security.** Spring Security (stateless, HTTP Basic, BCrypt) with roles `SHIPPER`, `HUB_OPERATOR`, `OPS`;
  `denyAll` by default; PII-minimised public projection; rate limiting. See
  [security-threat-model.md](../security-threat-model.md).
- **Resilience and observability.** Resilience4j circuit breaker + rate limiter with health indicators; Actuator
  health, metrics, `circuitbreakers` and `ratelimiters` endpoints; structured log line per notification
  (`[notification]`).
- **Configuration.** Business parameters (`logistics.pricing.*`), simulation knobs (`logistics.carrier-simulation.*`)
  and secrets (env vars) are externalised in `application.yml`; the profile `postgres` switches the datasource.
- **Time and identity.** `Clock` is injected (deterministic tests); tracking numbers come from `SecureRandom`;
  all timestamps are UTC `Instant`s stored as `TIMESTAMP WITH TIME ZONE`.
- **Testing strategy (test pyramid).**
  | Level | Count | Examples |
  |---|---|---|
  | Pure domain unit | 35 | `ShipmentTest`, `PricingStrategyTest`, `ValueObjectTest` |
  | Application with fakes | 5 | `ShipmentApplicationServiceTest` |
  | MockMvc contract / security / resilience | 18 | `ShipmentApiContractTest`, `ApiSecurityTest`, `CarrierCircuitBreakerTest`, `PublicTrackingRateLimitTest`, `OpenApiContractTest` |
  | Persistence integration | 2 | `ShipmentPersistenceAdapterTest` |
  | Architecture fitness | 8 | `ArchitectureFitnessTest` |
- **API documentation.** springdoc generates OpenAPI 3.0. `OpenApiContractTest` asserts it and exports
  `docs/openapi/contract.json`; CI fails if the committed contract is stale.

---

## 9. Architecture Decisions
| ADR | Decision |
|---|---|
| [0001](../adr/0001-architectural-style.md) | Hexagonal modular monolith per bounded context |
| [0002](../adr/0002-data-isolation.md) | Private database per context, Flyway, separate persistence model, optimistic locking |
| [0003](../adr/0003-resilience-strategy.md) | Circuit breaker with graceful degradation on the carrier; rate limiter on public tracking |

## 10. Quality Requirements
See [quality-scenario.md](../quality-scenario.md) for the 6-part fault-tolerance scenario and the utility tree.

## 11. Risks and Technical Debt
| Risk / debt | Impact | Mitigation / next step |
|---|---|---|
| No transactional outbox: events lost on crash between save and publish | Missing notifications/invoices | Outbox table + relay to Kafka |
| Pending carrier pickups have no automated retry | Manual ops backlog during long outages | Scheduled retry job consuming `CarrierPickupRequestedEvent(PENDING)` |
| No per-shipper ownership check (IDOR) | Information disclosure between shippers | `ShipperId` on aggregate, checked in use cases |
| `@ElementCollection` rewrite on every save | Write amplification for long tracking histories | Append-only scan table / separate tracking aggregate |
| Rate limiter and breaker state per instance | Inconsistent limits when scaled out | Gateway-level limits / Redis-backed limiter |
| H2 vs PostgreSQL in tests | Dialect bugs found late | Testcontainers job in CI |
