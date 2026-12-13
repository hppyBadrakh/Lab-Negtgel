# ADR-0003: Circuit Breaker & Rate Limiter

## Status
Accepted (2026-12)

## Context
- **Carrier outages during peak.** Booking a shipment requires a pickup request to the third-party line-haul
  carrier (MNX). Its API regularly degrades at peak (HTTP 503, response times above 10 s around Tsagaan Sar and
  11.11 sales). In the naive design the booking thread waits for the carrier, and Tomcat's 200 request threads
  are exhausted within seconds at about 50 bookings/s. Then **every** endpoint fails, including tracking, which
  has nothing to do with the carrier: a cascading failure.
- **Business priority.** Losing a booking loses revenue. A pickup can be arranged minutes later, so the shipper
  must not be punished for the carrier's outage.
- **Public tracking is anonymous.** `GET /api/v1/tracking/{tn}` is the most exposed endpoint. Scrapers and
  enumeration bots (STRIDE: DoS, Information Disclosure) can saturate the database.
- Quality goal #1 is fault tolerance; see the scenario in [quality-scenario.md](../quality-scenario.md).

## Decision
1. **Resilience4j Circuit Breaker `carrierGateway`** on `CarrierGatewayAdapter.requestPickup()`, which is the only
   remote call:
   - `COUNT_BASED` window of 10 calls, evaluated after at least 5 calls, opens at **50% failure** *or* **50% slow
     calls (> 2 s)**.
   - Stays OPEN for 15 s, then HALF_OPEN with 3 probe calls. Recovery is automatic.
   - Only `CarrierApiException` (technical failures) is recorded. Business rejections (`REJECTED`) are not
     failures.
2. **Graceful degradation instead of failure.** The fallback `deferPickup()` returns
   `CarrierBooking.pending(...)`. The booking succeeds (HTTP 200) with
   `carrierBooking.status = PENDING_CONFIRMATION`, the domain allows a later upgrade to `CONFIRMED`, and a
   `CarrierPickupRequestedEvent(PENDING)` is published for the ops dashboard and the retry job.
3. **The remote call is made outside any database transaction.** The use case loads, then calls the carrier, then
   saves in one short transaction ([ADR-0002](0002-data-isolation.md)), so a slow carrier never pins a JDBC
   connection.
4. **Resilience4j Rate Limiter `publicTracking`**: 20 requests/s per instance, `timeout 0` (reject immediately,
   don't queue). Excess requests get **HTTP 429** with a `Retry-After` header as an RFC 9457 problem.
5. Breaker and limiter state are exposed via `/actuator/health` and `/actuator/circuitbreakers` for alerting.

## Consequences

### Positive Consequences
- During a total carrier outage, 100% of bookings still succeed. After 5 failed calls the carrier is no longer
  called, and short-circuited calls return in well under 5 ms (`CarrierCircuitBreakerTest`: 100 calls, 0 reached
  the carrier).
- No thread waits on a dead dependency, so tracking and quotes stay available (bulkheading by fast failure).
- Automatic recovery without redeploying. Health endpoints make the state observable.
- Anonymous traffic cannot starve authenticated booking traffic of database capacity.

### Operational Costs Accepted (MANDATORY: AT LEAST TWO)
1. **Eventual consistency and an operational backlog.** Every booking made while the breaker is OPEN is
   `PENDING_CONFIRMATION`. Someone must turn those into real pickups. The automated retry job (consuming
   `CarrierPickupRequestedEvent`) is **not built yet**, so today this is a manual ops queue. A long outage at
   peak can create thousands of pending pickups and missed same-day collection SLAs, while the customer saw
   "booked".
2. **False rejections and tuning burden.** When OPEN, the breaker rejects **all** calls for 15 s, including ones
   the carrier would have accepted. The thresholds (10/5/50%/2 s/15 s) are guesses that must be re-tuned against
   production metrics. Too sensitive means needless pending bookings; too lax means thread exhaustion returns.
   That requires dashboards and alerts on `resilience4j_circuitbreaker_state`.
3. **Orphaned carrier pickups.** Because the carrier call precedes the save, a booking that then fails with an
   optimistic-lock 409 leaves a confirmed pickup at the carrier with no booked shipment on our side. This needs
   a compensating cancel (planned) or a nightly reconciliation report.
4. **Per-instance limits.** The rate limiter keeps state in memory. With N replicas the effective limit is
   N x 20/s, and a busy office behind one NAT address can hit 429s. Moving the limit to the API gateway or Redis
   is the planned fix.

## Rejected Alternatives
- **Retry with backoff only (no circuit breaker).** Evaluated because it is simpler and hides short blips.
  Rejected because during a real outage retries **multiply** the load on the failing carrier (3 attempts mean
  3x the traffic) and hold request threads even longer. That is precisely the thread-exhaustion symptom we must
  remove. A small Retry *inside* a breaker may be added later.
- **Fail the booking with 503 when the carrier is down.** Simplest and strongly consistent. Rejected for business
  reasons: it turns a partner's outage into our lost revenue at the moment of highest demand.
- **Fully asynchronous pickup requests via a transactional outbox + broker.** The cleanest long-term design: no
  remote call on the request path at all. Rejected for this phase because it needs Kafka/RabbitMQ, an outbox
  table and a relay process. It is the target architecture once volume justifies the infrastructure.
