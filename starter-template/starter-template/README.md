# Smart Logistics & Parcel Freight - Architectural Capstone

> **Student Name:** Khurel-Ochir Badrakh
> **Student ID:** 24b1num2302
> **Assigned Domain:** Smart Logistics & Parcel Freight
> **Repository:** [github.com/hppyBadrakh/Lab-Negtgel](https://github.com/hppyBadrakh/Lab-Negtgel) (folder `starter-template/starter-template`) · branch `spike/smart-logistics-parcel-freight` locally
> **Course:** ICSI304 - Software Architecture and Design, Winter 2026/2027

The **Shipment Management** bounded context of a parcel and freight carrier operating in Mongolia with
cross-border lanes. Shippers get itemised quotes, create and book shipments (the booking requests a pickup from a
third-party line-haul carrier), hub operators record scans, and recipients track parcels anonymously.

Java 21 · Spring Boot 3.5 · Hexagonal architecture · Resilience4j · springdoc OpenAPI 3.0 · JPA + Flyway
(H2 / PostgreSQL) · Spring Security · ArchUnit · Docker multi-stage · GitHub Actions

---

## 1. Problem Statement & "Before" Anti-Pattern

A typical first version of a parcel booking system is one `ShipmentService` that:

```java
@Transactional                                   // DB connection held for the whole method ...
public Shipment book(Long id) {
    Shipment s = repo.findById(id).get();        // anemic JPA entity with public setters
    double price = s.getType().equals("EXPRESS") // pricing as if/else chains, copy-pasted into the quote endpoint
        ? 12000 + s.getWeight() * 2500 : 5000 + s.getWeight() * 1200;
    if (s.getCountry() != "MN") price += 25000;  // bug-prone rules everywhere
    CarrierResponse r = carrierSdk.createPickup(s);  // ... while waiting up to 30 s on a third party
    s.setStatus("BOOKED"); s.setPrice(price);    // any class can set any status
    return repo.save(s);
}
```

How it fails:

- **Under load, cascading failure.** At the Tsagaan Sar / 11.11 peak the carrier API slows to over 10 s. Every
  booking thread blocks on the carrier while holding a DB connection. The 10 pooled connections and 200 Tomcat
  threads are exhausted in seconds, so **tracking and quoting go down too**, even though they never call the
  carrier.
- **Under change, rules can be bypassed.** Status is a free string set from controllers, batch jobs and services.
  A cancelled shipment can be scanned "DELIVERED" and parcels can be added after the price was fixed. Each new
  surcharge means editing several `if` chains, and testing needs the full Spring context plus a database.
- **Under concurrency, lost updates.** A shipper's cancel and a courier's pickup scan overwrite each other, so the
  last writer wins silently.
- **Privacy.** The public tracking page returns the whole entity, including the recipient's street address and
  the price.

## 2. The "After" Architectural Solution

| Pillar | What was built | Where |
|---|---|---|
| **1 DDD** | Context map (7 contexts), ubiquitous-language glossary; `Shipment` aggregate root enforcing 6 invariants; immutable value-object **records** (`Weight`, `Dimensions`, `Address`, `Money`, `TrackingNumber`, `Parcel`, ...); 7 **sealed** domain-event records | [`docs/contexts.md`](docs/contexts.md), `domain/` |
| **2 C4 & arc42** | Mermaid C4 L1/L2/L3; arc42 sections 1-11 | [`docs/c4/`](docs/c4), [`docs/arc42/`](docs/arc42/architecture-documentation.md) |
| **3 GoF** | **Builder** (`Shipment.Builder`), **Factory** (`PricingStrategyFactory`), **Strategy** (3 tariffs), **Decorator** (fuel / customs surcharges), **Adapter** (carrier ACL, JPA adapter), plus Observer (events) | `domain/pricing`, `infrastructure/carrier` |
| **4 REST & OpenAPI** | Hexagonal style with a framework-free domain *and* application layer; 9 operations returning 200/201/204/400/401/403/404/409/429 with RFC 9457 problem details; OpenAPI 3.0 at `/swagger-ui.html`; async event side-channel | `infrastructure/presentation`, [`docs/openapi/contract.json`](docs/openapi/contract.json) |
| **5 Quality & ADRs** | ISO 25010 fault-tolerance scenario + utility tree; Resilience4j **circuit breaker** (carrier) and **rate limiter** (public tracking); 3 Nygard ADRs with 4 operational costs and 2-3 rejected alternatives each | [`docs/quality-scenario.md`](docs/quality-scenario.md), [`docs/adr/`](docs/adr) |
| **6 Security & DevOps** | STRIDE model (20 threats); role-based security; multi-stage non-root Docker image; GitHub Actions pipeline (verify -> ArchUnit -> OpenAPI drift check -> Docker build); **68 automated tests** | [`docs/security-threat-model.md`](docs/security-threat-model.md), `Dockerfile`, [`capstone-ci.yml`](https://github.com/hppyBadrakh/Lab-Negtgel/blob/main/.github/workflows/capstone-ci.yml) |

Result: a carrier outage turns bookings into `PENDING_CONFIRMATION` in under 5 ms instead of taking the platform
down. Business rules live in one aggregate that is unit-tested without Spring. Lost updates become an explicit
`409`. The architecture rules are checked on every build.

## 3. How to Run & Verify

Prerequisite: **JDK 21+** (tested on 21 and 25). Maven is provided by the wrapper.

```bash
# 1. Compile and run the full automated suite (domain unit, MockMvc contract, resilience, security, ArchUnit)
./mvnw clean verify            # Windows: mvnw.cmd clean verify

# 2. Run the application locally (H2 in-memory DB, Flyway migrations applied automatically)
./mvnw spring-boot:run

# 3. Explore interactive OpenAPI 3.0 / Swagger UI documentation
#    http://localhost:8080/swagger-ui.html   ("Authorize" -> shipper / shipper-dev)

# 4. Build the Docker image, or run the prod-like stack with PostgreSQL
docker build -t smart-logistics-shipment:1.0.0 .
docker compose up --build
```

**Demo users (dev defaults, override with env vars `SHIPPER_PASSWORD`, `OPERATOR_PASSWORD`, `OPS_PASSWORD`):**

| User | Password | Role | Can |
|---|---|---|---|
| `shipper` | `shipper-dev` | SHIPPER | create, add/remove parcels, book, cancel, read |
| `hub-operator` | `operator-dev` | HUB_OPERATOR | record scans |
| `ops` | `ops-dev` | OPS, SHIPPER | everything a shipper can + actuator metrics |
| *(anonymous)* | | | quotes, public tracking, API docs, health |

**Quick API tour (bash + curl):**
```bash
B=http://localhost:8080/api/v1
# Quote (anonymous): STANDARD, 4.2 kg in a 40x30x20 box, Mongolia -> China
curl -s -X POST $B/quotes -H 'Content-Type: application/json' \
  -d '{"serviceLevel":"STANDARD","originCountry":"MN","destinationCountry":"CN","parcels":[{"weightKg":4.2,"lengthCm":40,"widthCm":30,"heightCm":20}]}'

# Create a draft (201 + Location) and book it (200)
ID=$(curl -s -u shipper:shipper-dev -X POST $B/shipments -H 'Content-Type: application/json' \
  -d '{"sender":{"street":"Peace Avenue 17","city":"Ulaanbaatar","postalCode":"14200","countryCode":"MN"},
       "recipient":{"street":"Central Street 5","city":"Darkhan","postalCode":"45000","countryCode":"MN"},
       "serviceLevel":"EXPRESS","parcels":[{"weightKg":3,"lengthCm":30,"widthCm":20,"heightCm":20}]}' | jq -r .shipmentId)
curl -s -u shipper:shipper-dev -X POST $B/shipments/$ID/booking | jq '{status, bookedPrice, carrierBooking, trackingNumber}'

# Scan as hub operator, then track anonymously
curl -s -u hub-operator:operator-dev -X POST $B/shipments/$ID/tracking-events -H 'Content-Type: application/json' \
  -d '{"scanType":"PICKED_UP","location":"Ulaanbaatar"}' | jq .status
TN=$(curl -s -u shipper:shipper-dev $B/shipments/$ID | jq -r .trackingNumber)
curl -s $B/tracking/$TN | jq
```

**Circuit breaker demo** (carrier permanently down):
```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--logistics.carrier-simulation.failure-rate=1.0
# book 5+ shipments -> carrierBooking.status = PENDING_CONFIRMATION, then:
curl -s localhost:8080/actuator/health | jq .components.circuitBreakers   # state: OPEN
```

### REST API
| Method & path | Role | Success | Errors |
|---|---|---|---|
| `POST /api/v1/shipments` | SHIPPER | 201 + `Location` | 400, 401, 403, 409 |
| `GET /api/v1/shipments/{id}` | SHIPPER / OPS | 200 | 404 |
| `POST /api/v1/shipments/{id}/parcels` | SHIPPER | 201 + `Location` | 400, 404, 409 |
| `DELETE /api/v1/shipments/{id}/parcels/{parcelId}` | SHIPPER | 204 | 404, 409 |
| `POST /api/v1/shipments/{id}/booking` | SHIPPER | 200 | 404, 409 |
| `POST /api/v1/shipments/{id}/tracking-events` | HUB_OPERATOR | 200 | 400, 404, 409 |
| `POST /api/v1/shipments/{id}/cancellation` | SHIPPER | 200 | 400, 404, 409 |
| `POST /api/v1/quotes` | anonymous | 200 | 400, 409 |
| `GET /api/v1/tracking/{trackingNumber}` | anonymous, rate-limited | 200 | 404, 429 |

## 4. Architectural Artifacts Index
- **Strategic Bounded Contexts & Glossary:** [`docs/contexts.md`](docs/contexts.md)
- **arc42 Architecture Documentation:** [`docs/arc42/architecture-documentation.md`](docs/arc42/architecture-documentation.md)
- **C4 Architecture Diagrams (Mermaid):**
  [`l1-context`](docs/c4/l1-context.mmd) · [`l2-container`](docs/c4/l2-container.mmd) · [`l3-component`](docs/c4/l3-component.mmd)
- **Architecture Decision Records:**
  - [`docs/adr/0001-architectural-style.md`](docs/adr/0001-architectural-style.md) - Hexagonal modular monolith
  - [`docs/adr/0002-data-isolation.md`](docs/adr/0002-data-isolation.md) - Private DB, separate persistence model, optimistic locking
  - [`docs/adr/0003-resilience-strategy.md`](docs/adr/0003-resilience-strategy.md) - Circuit breaker + rate limiter
- **ISO 25010 Quality Scenario & Utility Tree:** [`docs/quality-scenario.md`](docs/quality-scenario.md)
- **STRIDE Threat Model:** [`docs/security-threat-model.md`](docs/security-threat-model.md)
- **OpenAPI 3.0 Contract (generated by the build):** [`docs/openapi/contract.json`](docs/openapi/contract.json)
- **Live Defense Script & ATAM Retrospective:** [`docs/defense-guide.md`](docs/defense-guide.md)
- **CI:** GitHub Actions workflow [`.github/workflows/capstone-ci.yml`](https://github.com/hppyBadrakh/Lab-Negtgel/blob/main/.github/workflows/capstone-ci.yml) at the root of the Lab-Negtgel repository. `.gitlab-ci.yml` is kept only because the handout's repository structure lists it; it is not run.

## 5. Repository Layout
```
src/main/java/com/architecture/capstone/
├── domain/                 # pure Java 21 - no framework imports (ArchUnit-enforced)
│   ├── shared/             # Money, DomainEvent, DomainException hierarchy
│   ├── shipment/           # Shipment aggregate (+Builder, Snapshot), value objects, enums
│   │   └── event/          # sealed ShipmentEvent + 7 event records
│   ├── pricing/            # Strategy, Decorator, Factory
│   └── port/               # outbound ports
├── application/            # use cases (framework-free), inbound ports, commands, views, mapper
└── infrastructure/
    ├── presentation/       # REST controllers, request DTOs, ProblemDetail handler
    ├── persistence/        # JPA entity, mapper, repository adapter (optimistic lock)
    ├── carrier/            # ACL adapter + circuit breaker, simulated carrier client
    ├── messaging/          # event publisher adapter, @Async listeners, audit trail
    └── config/             # composition root, security, OpenAPI, async, properties
src/main/resources/db/migration/   # Flyway schema
src/test/java/...                  # 68 tests: domain, application, MockMvc, resilience, security, persistence, ArchUnit
```
