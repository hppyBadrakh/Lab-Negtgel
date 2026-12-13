# Live Defense Guide (8-10 min) & ATAM Retrospective

> Speaker notes for the W15-16 defense. Times follow the handout's protocol.

## Minutes 1-2: Domain, Bounded Contexts, C4 L2
- **One sentence:** "Shipment Management is the core of a parcel & freight carrier. It prices, books and tracks
  shipments and depends on an unreliable third-party carrier for pickups."
- Show [`contexts.md`](contexts.md) context map. Point out **ACL** to the carrier, **OHS/Published Language** to
  hub scanners, and **events** to Notification/Billing.
- Show [`l2-container.mmd`](c4/l2-container.mmd). Be explicit about which containers are *implemented* (Shipment
  Service, DB, async side-channel) and which are *planned* (gateway, billing, Kafka).
- Glossary hooks the examiner may test: **chargeable weight = max(actual, L x W x H / 5000)**, stale quote,
  PENDING_CONFIRMATION, return-to-sender after 3 attempts.

## Minutes 3-5: Live Code Demo
```bash
./mvnw verify          # 68 tests, BUILD SUCCESS. Point at: ShipmentTest, ShipmentApiContractTest, ArchitectureFitnessTest
```
Then show, in this order (about 30 s each):
1. `Shipment.recordScan` - the lifecycle `switch` and the chronological-scan invariant.
2. `PricingStrategyFactory` - Strategy + Decorator + Factory in 10 lines; `PricingStrategyTest.decorators_compose_in_any_order...`
   proves why the factory owns the order.
3. `CarrierGatewayAdapter` - Adapter/ACL translation (kg -> grams, `SVC_AIR_NXT`) and `@CircuitBreaker` fallback.
4. `ArchitectureFitnessTest` - temporarily add `import org.springframework.stereotype.Component;` + `@Component`
   to `Money` and re-run: the build fails with the rule's message. Revert.
5. Optional live breaker: run with `--logistics.carrier-simulation.failure-rate=1.0`, book 5 shipments in Swagger,
   show `/actuator/health` -> `carrierGateway: OPEN`.

## Minutes 6-8: ATAM Tradeoff Retrospective

### Scenarios analysed
| ID | Scenario | Architectural approach |
|---|---|---|
| R1 | Carrier outage at peak (primary) | Circuit breaker + degrade to pending (ADR-0003) |
| R3 | Concurrent scan and cancel | Optimistic locking (ADR-0002) |
| M1 | Finance adds a new surcharge | Decorator + Factory |
| S2 | Bot floods public tracking | Rate limiter |

### Sensitivity points
- **Breaker thresholds** (window 10, min 5 calls, 50%, slow-call 2 s, open 15 s). Small changes swing the system
  between thread exhaustion and needless pending bookings.
- **Rate-limit value** (20 req/s per instance). It directly trades availability for legitimate bursts against
  DB protection.
- **Async pool size / queue** (2-4 threads, 500 queue). It decides whether event bursts are absorbed or dropped.

### Tradeoff points
| Decision | Improves | Costs |
|---|---|---|
| Degrade to `PENDING_CONFIRMATION` | Availability, revenue | Consistency (eventual), ops backlog, orphaned pickups |
| Separate persistence model | Modifiability, testability | Mapping code (28% of classes), write amplification |
| Remote call outside DB transaction | Throughput, pool safety | Atomicity: confirmed pickup + failed save requires compensation |
| In-process events | Simplicity, latency | Durability (no outbox) |
| Optimistic locking | Integrity without locks | Client-visible 409s at peak |

### Risks / non-risks
- **Risks:** no outbox; no pickup retry job; IDOR (no owner check); per-instance limits; H2/PostgreSQL parity.
- **Non-risks:** lost updates (tested), domain purity (ArchUnit), price tampering (server-side pricing), carrier
  thread exhaustion (tested).

### "Under what circumstances would this architecture break down?"
Answer with concrete thresholds:
1. **Long carrier outage at peak.** Bookings keep succeeding, but every one is PENDING. Without the retry job,
   thousands of pickups are missed, so the system is *available but not doing its job*. Fix: outbox + retry
   worker, alerting on the count of PENDING shipments.
2. **Horizontal scale-out to N replicas.** Rate limits and breaker states diverge per instance, in-memory audit
   and events fragment, and the effective tracking limit becomes N x 20/s. Fix: gateway/Redis limits, Kafka.
3. **Hub throughput growth** (thousands of scans per minute on long-haul shipments with 100+ checkpoints).
   `@ElementCollection` rewrites all scan rows per scan, and optimistic-lock conflicts on hot shipments rise. Fix:
   split tracking into its own append-only aggregate/table, or a CQRS read model for tracking.
4. **Crash between save and publish.** Events are lost silently, so there is no invoice and no notification. Fix:
   transactional outbox.
5. **Multi-carrier, multi-tenant B2B.** One `CarrierGatewayPort` and no ownership model are not enough. You need a
   carrier-selection strategy and a `ShipperId` on the aggregate (IDOR fix).
6. **Organisational scale.** When several teams own Rating, Tracking and Booking, one deployable becomes a
   coordination bottleneck. Extract Rating first (its model is already separate) and then Tracking (read-heavy).

## Minutes 9-10: Likely Questions
- *Why is the application layer free of `@Service`/`@Transactional`?* The transaction boundary is the repository
  save (one aggregate per transaction), and the remote call must not sit inside a DB transaction. The composition
  root wires the plain classes (ADR-0001).
- *Why records for value objects?* Immutability, value equality and compact-constructor validation for free. An
  invalid `Weight` cannot exist.
- *Why is `Parcel` a record although it has an id?* It is an entity local to the aggregate but immutable: parcels
  are replaced, never edited. Identity matters only for removal.
- *Why is the breaker on the adapter and not the controller?* Resilience is an infrastructure concern of one
  outbound dependency. The domain only knows the contract "never throws, may return PENDING".
- *Difference between Adapter and Decorator here?* Adapter changes the **interface** (carrier API to
  `CarrierGatewayPort`). Decorator keeps the **same** interface (`PricingStrategy`) and adds behaviour.
