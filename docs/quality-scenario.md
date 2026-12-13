# ISO 25010 Quality Attribute Scenario: Reliability -> Fault Tolerance

> Primary quality goal of the Shipment Service (arc42 section 1.2, priority 1).
> ISO/IEC 25010 characteristic **Reliability**, sub-characteristic **Fault tolerance**: *"degree to which a system
> operates as intended despite the presence of hardware or software faults"*. Here the fault lives in a
> third-party carrier.

## 1. Six-Part Scenario

| Dimension | Specification & Metric |
|---|---|
| **Source** | External line-haul carrier pickup API (MNX), a third-party system outside our control. |
| **Stimulus** | The carrier API fails: returns HTTP 503 or responds slower than 2 s for **>= 50% of the last 10 pickup requests**, and keeps failing for 10 minutes. |
| **Environment** | Normal operation at seasonal peak (Tsagaan Sar / 11.11 sales): ~50 booking requests/s plus ~200 tracking requests/s, one service instance (200 Tomcat threads). |
| **Artifact** | `ShipmentApplicationService.bookShipment` -> `CarrierGatewayPort` -> `CarrierGatewayAdapter` guarded by the Resilience4j circuit breaker **`carrierGateway`**. |
| **Response** | The breaker trips to **OPEN** and short-circuits further pickup calls into the fallback `deferPickup()`. Bookings still complete (shipment `BOOKED`, `carrierBooking.status = PENDING_CONFIRMATION`) and a `CarrierPickupRequestedEvent(PENDING)` is published for ops. After 15 s the breaker goes **HALF_OPEN**, sends 3 probes, and closes automatically when the carrier recovers. Breaker state is visible at `/actuator/health`. |
| **Response Measure** | 1. **100%** of booking requests during the outage return **HTTP 200** (zero 5xx caused by the carrier). 2. After the breaker opens, **0** further requests reach the carrier until HALF_OPEN. 3. Short-circuited pickup calls complete in **< 5 ms** on average (no remote I/O). 4. **No request thread blocks > 2 s** on the carrier once OPEN, so tracking p99 latency stays < 300 ms. 5. Recovery to CLOSED within **<= 15 s + 3 successful probes** after the carrier is healthy again, without redeployment. |

## 2. How the Scenario Is Verified (traceability)

| Measure | Evidence | Where |
|---|---|---|
| 1 - bookings return 200 during outage | `booking_api_returns_200_with_pending_pickup_while_carrier_is_down` | `CarrierCircuitBreakerTest` |
| 2 - no calls reach the carrier while OPEN | `breaker_opens_after_failure_threshold_and_short_circuits_into_fallback`: 5 failing calls open the breaker; the next **100** calls are *not permitted*; `verify(carrierApi, times(5))` | `CarrierCircuitBreakerTest` |
| 3 - fallback < 5 ms | same test asserts average fallback latency < 5,000 us | `CarrierCircuitBreakerTest` |
| 4 - no thread blocking | design: breaker open means no I/O; `slow-call-duration-threshold: 2s` trips on latency as well as errors | `application.yml` |
| 5 - automatic recovery | `automatic-transition-from-open-to-half-open-enabled: true`, `wait-duration-in-open-state: 15s`; live demo with `--logistics.carrier-simulation.failure-rate=1.0` -> `0.0` | `application.yml`, defense guide |

## 3. Architectural Tactics Applied

| Tactic (Bass/Clements/Kazman) | Implementation |
|---|---|
| Detect faults: *exception detection, timeout/slow-call detection* | Resilience4j records `CarrierApiException` and calls > 2 s |
| Recover: *degradation* | Fallback to `PENDING_CONFIRMATION`; the domain allows a later `CONFIRMED` |
| Prevent: *removal from service* (circuit breaker) | OPEN state isolates the failing dependency |
| Resource management: *limit event response* | `publicTracking` rate limiter (20 req/s, immediate 429) |
| Keep the transaction short | Remote call outside the DB transaction (ADR-0002/0003) |

## 4. Quality Attribute Utility Tree

Ratings are (Importance to business, Difficulty / architectural risk): H = high, M = medium, L = low.

```mermaid
graph LR
    U((Utility)) --> R[Reliability]
    U --> P[Performance efficiency]
    U --> S[Security]
    U --> M[Maintainability]
    U --> C[Compatibility]

    R --> R1["Fault tolerance: carrier outage at peak -> 100% bookings succeed in degraded mode (H,H)  ★ this document"]
    R --> R2["Recoverability: breaker closes automatically <= 15 s after carrier recovers (H,M)"]
    R --> R3["Data integrity: concurrent scan + cancel never loses an update -> 409 (H,M)"]
    P --> P1["Time behaviour: public tracking p99 < 300 ms at 200 req/s (M,M)"]
    P --> P2["Capacity: 50 bookings/s on one instance without thread exhaustion (H,H)"]
    S --> S1["Confidentiality: public tracking reveals no street/postal code/price (H,L)"]
    S --> S2["Availability: anonymous floods are cut at 20 req/s with 429 (M,L)"]
    S --> S3["Authorisation: only HUB_OPERATOR may record scans (H,L)"]
    M --> M1["Modifiability: new surcharge = 1 new Decorator, 0 changes to aggregate (M,L)"]
    M --> M2["Testability: domain rules unit-tested without Spring in < 1 s (H,L)"]
    M --> M3["Architecture conformance: ArchUnit fails build on layer violation (M,L)"]
    C --> C1["Interoperability: OpenAPI 3.0 contract exported & drift-checked in CI (M,L)"]
```

| ID | Attribute refinement | Scenario (short) | (I, D) | Covered by |
|---|---|---|---|---|
| R1 | Fault tolerance | Carrier down at peak, bookings still succeed | **(H, H)** | CB + fallback, `CarrierCircuitBreakerTest` |
| R2 | Recoverability | Carrier recovers, service self-heals | (H, M) | half-open config |
| R3 | Integrity | Two writers on one shipment | (H, M) | `@Version`, `ShipmentPersistenceAdapterTest` |
| P1 | Time behaviour | Tracking under load | (M, M) | rate limiter, read-only tx, index on tracking number |
| P2 | Capacity | 50 bookings/s | (H, H) | no remote call inside DB tx, CB fast-fail |
| S1 | Confidentiality | Stranger knows a tracking number | (H, L) | `PublicTrackingView` projection |
| S2 | Availability | Bot floods tracking | (M, L) | `publicTracking` limiter, `PublicTrackingRateLimitTest` |
| S3 | Authorisation | Shipper forges a DELIVERED scan | (H, L) | role rules, `ApiSecurityTest` |
| M1 | Modifiability | Finance adds a "remote area" surcharge | (M, L) | Decorator + Factory |
| M2 | Testability | Change a booking rule | (H, L) | pure domain tests |
| M3 | Conformance | Developer imports JPA into domain | (M, L) | `ArchitectureFitnessTest` |
| C1 | Interoperability | Hub scanner team generates a client | (M, L) | `docs/openapi/contract.json`, CI drift check |
