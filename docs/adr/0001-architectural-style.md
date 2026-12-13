# ADR-0001: Hexagonal Modular Monolith

## Status
Accepted (2026-11, Topic Lock W8)

## Context
Shipment Management is the core domain. Its rules (chargeable weight, service-level limits, the scan lifecycle,
3-attempt return-to-sender, no cancellation after pickup) change whenever operations or sales change the product,
for example a new service level or a new surcharge. The current state of the problem space has these concrete
symptoms:

- **Business rules scattered across layers.** In the typical "before" code a `ShipmentService` holds `if/else`
  pricing chains, controllers validate weight limits, and JPA entities expose setters, so `status = DELIVERED` can
  be set from anywhere. A rule change means editing 4-5 classes, and tests need a running Spring context and
  database (slow feedback, about 10 s per test class).
- **Volatile infrastructure.** The line-haul carrier is a third party and may be replaced or joined by a second
  carrier. The notification channel (SMS/e-mail/push) and the persistence engine (H2 locally, PostgreSQL in
  production) also vary. None of these should force changes in the domain.
- **Team size and scope.** One developer, one bounded context, 6 weeks. Operating several services (network
  calls, distributed tracing, per-service CI) would consume the budget without business benefit yet.

## Decision
Build the Shipment Management bounded context as **one deployable Spring Boot 3 service (a modular monolith per
bounded context) structured as Hexagonal Architecture (Ports & Adapters):**

| Ring | Package | Allowed dependencies | Contents |
|---|---|---|---|
| Domain | `domain..` | JDK only | `Shipment` aggregate, value-object records, sealed `ShipmentEvent`s, pricing Strategy/Decorator/Factory, outbound **ports** |
| Application | `application..` | domain | Use cases behind **inbound ports** (`ManageShipmentUseCase`, ...), commands, views, DTO mapper; no Spring annotations |
| Adapters | `infrastructure.presentation / persistence / carrier / messaging` | application, domain, frameworks | REST controllers, JPA adapter, carrier ACL with circuit breaker, Spring event publisher |
| Composition root | `infrastructure.config` | everything | `@Bean` wiring of the framework-free use cases |

The rules are **executable**: `ArchitectureFitnessTest` (ArchUnit) fails the build if the domain imports Spring,
Jakarta, Hibernate, Resilience4j or Jackson, if adapters depend on each other (onion rule), if controllers bypass
the inbound ports, or if the top-level packages form a cycle.

Domain events are published **in-process** (Spring `ApplicationEventPublisher` + `@Async` listeners) behind
`DomainEventPublisherPort`. A message broker can replace this later without domain changes.

## Consequences

### Positive Consequences
- **Fast, framework-free tests:** 40 domain and application tests run in under 0.5 s with no Spring context
  (`ShipmentTest`, `PricingStrategyTest`, `ShipmentApplicationServiceTest` with hand-written fakes).
- **Replaceable infrastructure:** a second carrier or a Kafka publisher is a new adapter class plus one `@Bean`
  line. The domain and use cases are untouched.
- **One process to deploy, debug and monitor.** No network hops between modules. Transactions and stack traces
  stay local.
- **Extraction path:** `domain.pricing` already has its own model (`PricingContext`, `RateQuote`), so Rating &
  Tariffs can become a separate service by replacing the in-process factory with an HTTP adapter.

### Operational Costs Accepted (MANDATORY: AT LEAST TWO)
1. **Mapping code volume and extra allocations.** A request crosses 4 representations:
   `CreateShipmentRequest` -> `CreateShipmentCommand` -> `Shipment` (+ `Snapshot`) -> `ShipmentJpaEntity`, and back
   through `ShipmentView`. 27 of the 96 production classes (28%) exist only to carry or translate data (DTOs, views, commands, mappers, persistence and carrier models). Every request allocates these
   short-lived objects (more young-generation GC pressure), and every new field must be added in 4-5 places,
   which creates a risk of silently dropping data. `ShipmentPersistenceAdapterTest`'s round-trip comparison exists
   only to catch that.
2. **Indirection and onboarding cost.** Following one HTTP call means going through controller -> inbound port ->
   service -> aggregate -> outbound port -> adapter, 6 hops. Manual `@Bean` wiring in `BeanConfiguration` is code
   that Spring's component scan would otherwise write for free, and the ArchUnit rules must be maintained
   alongside it.
3. **Shared fate (monolith).** One deployable means one failure domain and one scaling unit. A memory leak in the
   notification listener or a pricing hot-spot takes the whole service down, and public tracking (read-heavy)
   cannot be scaled independently of booking (write-heavy).
4. **In-process events are not durable.** If the JVM dies between `repository.save()` and `publisher.publish()`,
   the event is lost: no notification and no invoice. A transactional outbox is the documented follow-up.

## Rejected Alternatives
- **Classical 3-tier layered architecture with JPA annotations on domain entities.** Evaluated because it is
  Spring's default and needs about 40% less code. Rejected because the symptom we must remove is rules leaking
  into services and controllers. JPA forces public no-arg constructors and mutable fields on the aggregate, and
  every domain test would need a database. The invariants (frozen parcels, chronological scans) could be bypassed
  with a setter.
- **Microservices from day one** (Shipment, Rating, Tracking-Query, Notification as separate deployables).
  Rejected for now. With one team and unproven context boundaries, the costs would be distributed transactions
  for booking (price + shipment + pickup), network latency on every quote, and 4 pipelines and databases, without
  any independent scaling need being measured yet. This ADR keeps the option open: the boundaries are already
  ports.
