# ADR-0002: Private Database & Separate Persistence Model

## Status
Accepted (2026-11)

## Context
- Shipments are **long-lived and concurrently modified**. The shipper may cancel while a hub operator scans the
  same shipment, and two hub scanners can upload offline batches at once. A lost update (for example a
  `DELIVERED` scan overwritten by a stale `cancel`) is a real financial and customer-trust problem.
- In the "before" situation every team reads and writes one shared logistics database. Billing reads
  `shipment.price` directly and reporting joins across 30 tables. Renaming a column needs a cross-team
  release-train, and a slow report query locks the tables that booking writes to.
- Locally and in CI we need a database without Docker (fast feedback on student laptops). In production we need
  PostgreSQL.
- The domain model must stay free of persistence annotations ([ADR-0001](0001-architectural-style.md)).

## Decision
1. **Database per bounded context.** Shipment Management owns a private PostgreSQL 16 database (`shipments`),
   reachable only from the Shipment Service on the private network. No published port appears in
   `docker-compose.yml`. Other contexts integrate only through the REST API or domain events and never by SQL.
2. **Schema owned by versioned Flyway migrations** (`db/migration/V1__create_shipment_schema.sql`). Hibernate
   only *validates* the schema (`ddl-auto: validate`) and never alters it.
3. **Separate persistence model.** `ShipmentJpaEntity` (+ `ParcelEmbeddable`, `TrackingEventEmbeddable`) lives in
   `infrastructure.persistence`. `ShipmentPersistenceMapper` converts it to and from the aggregate's immutable
   `Shipment.Snapshot` (Memento-style).
4. **One aggregate = one transaction, with optimistic locking.** The aggregate carries the `version` it was
   loaded with. `JpaShipmentRepositoryAdapter.save()` opens a short transaction and rejects the write if the
   stored `@Version` differs, mapped to **HTTP 409 Concurrent modification**. No database transaction spans the
   remote carrier call ([ADR-0003](0003-resilience-strategy.md)).
5. **Portable SQL**: the same migration runs on H2 (dev/test) and PostgreSQL (prod, profile `postgres`).

## Consequences

### Positive Consequences
- Lost updates are impossible. `ShipmentPersistenceAdapterTest.concurrent_modification_of_the_same_version_is_rejected`
  proves the second writer is rejected.
- Schema changes are local to one team and reviewed as code. Hibernate cannot silently drift the schema in
  production.
- No DB locks are held while waiting on the network (carrier). Connection-pool usage per booking is two short
  transactions (read, then write) of a few milliseconds each.
- Tests run against the real migration with zero setup (`./mvnw verify`).

### Operational Costs Accepted (MANDATORY: AT LEAST TWO)
1. **Write amplification on collections.** Parcels and tracking events are `@ElementCollection`s rebuilt from the
   snapshot on every save, so each new scan rewrites all tracking-event rows of that shipment. A shipment with 40
   checkpoints writes about 40 rows to record one scan. This is acceptable at hundreds of scans per shipment, but
   it is the first thing to change (append-only `INSERT` for scans) if hub throughput grows.
2. **No cross-context joins: reporting costs extra infrastructure.** Finance can no longer
   `JOIN shipment ON invoice`. Every report needs a read model fed by events (CDC or a reporting DB), which means
   extra pipelines, storage and eventual-consistency lag that must be monitored.
3. **Client-visible concurrency conflicts.** Optimistic locking pushes conflicts to callers as 409s. Scanner apps
   must implement reload-and-retry, and support staff will see "Concurrent modification" tickets during peak
   (Tsagaan Sar, 11.11 sales).
4. **Dev/prod parity gap.** Tests run on H2, production runs on PostgreSQL. Dialect-specific behaviour
   (`TIMESTAMP WITH TIME ZONE` handling, locking, query plans) is not covered by `mvn verify`. Mitigation: the
   `postgres` profile with `docker compose up`, and Testcontainers as a planned CI job.

## Rejected Alternatives
- **Shared enterprise logistics database** (Billing and Reporting read the `shipment` table directly).
  Evaluated because it gives instant reporting and no event plumbing. Rejected because it is exactly the coupling
  symptom described above: every column becomes a cross-team contract, and analytical queries contend with
  booking writes.
- **JPA annotations directly on the `Shipment` aggregate.** Rejected because it breaks the domain purity enforced
  by ArchUnit and requires public setters and no-arg constructors that bypass invariants
  ([ADR-0001](0001-architectural-style.md)).
- **Event Sourcing** (store `ShipmentEvent`s as the source of truth). Attractive because tracking is naturally an
  event log. Rejected for this phase: snapshotting, upcasting of event schemas and projection rebuilds are too
  much operational complexity for one developer, and current-state CRUD queries are the main access pattern.
