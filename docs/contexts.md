# Strategic Domain-Driven Design: Bounded Contexts & Ubiquitous Language

> Domain: **Smart Logistics & Parcel Freight** - a parcel and palletised-freight carrier operating a hub network in
> Mongolia with cross-border lanes (e.g. Ulaanbaatar -> Erenhot/Beijing). Shippers (e-commerce merchants, SMEs,
> individuals) book shipments; hubs and couriers move them; recipients track them.

## 1. Subdomains and Bounded Contexts

| # | Bounded Context | Subdomain type | Responsibility | Status in this repository |
|---|---|---|---|---|
| 1 | **Shipment Management** | **Core** | Shipment lifecycle: drafting, parcels, booking, carrier pickup, tracking checkpoints, delivery attempts, cancellation. The reason customers pay us: *reliable, trackable delivery*. | **Implemented** (`domain.shipment`, REST API, PostgreSQL schema `shipments`) |
| 2 | **Rating & Tariffs** | Supporting | Turns *chargeable weight + service level + lane* into an itemised price (base tariff, fuel surcharge, customs fee). Changes monthly (fuel index) and per contract. | **Implemented as a module** (`domain.pricing`) inside the Shipment deployable, behind its own model (`PricingContext`, `RateQuote`) - first candidate for extraction |
| 3 | **Hub & Fleet Operations** | Supporting | Hubs, sort plans, courier routes, handheld scanners. Produces the *scans* that drive the shipment lifecycle. | External client of our API (role `HUB_OPERATOR`) - not implemented |
| 4 | **Carrier Integration** | Generic | Subcontracted line-haul carriers (simulated "MNX" carrier API) for pickups and long-distance legs. | **Implemented as an Anti-Corruption Layer** (`infrastructure.carrier`) over a simulated third-party API |
| 5 | **Customer Notification** | Generic | SMS / e-mail / push messages ("out for delivery", "delivered"). | **Stub listener** on the async event side-channel |
| 6 | **Billing & Invoicing** | Generic | Invoices shippers for booked shipments; reacts to `ShipmentBookedEvent` / `ShipmentCancelledEvent`. | Planned (event consumer) |
| 7 | **Identity & Access** | Generic | Authenticates shippers, hub operators, ops staff. | Spike: Spring Security HTTP Basic + roles; production: OIDC provider behind API gateway |

**Data ownership:** every context owns its data. Shipment Management owns the PostgreSQL database `shipments`
(tables `shipment`, `shipment_parcel`, `shipment_tracking_event`); no other context reads or writes it directly
(see [ADR-0002](adr/0002-data-isolation.md)). Other contexts learn about shipments only through the REST API
(Open Host Service) or published domain events.

## 2. Context Map

```mermaid
graph LR
    subgraph core["Core"]
        SM["<b>Shipment Management</b><br/>(this service)"]
    end
    subgraph supporting["Supporting"]
        RT["Rating & Tariffs<br/>(module in same deployable)"]
        HUB["Hub & Fleet Operations"]
    end
    subgraph generic["Generic / External"]
        CAR["Line-haul Carrier API<br/>(3rd party, MNX)"]
        NOTIF["Customer Notification"]
        BILL["Billing & Invoicing"]
        IAM["Identity & Access"]
    end

    RT -- "Customer/Supplier<br/>(SM = customer: consumes RateQuote)" --> SM
    HUB -- "calls OHS / Published Language<br/>(REST + OpenAPI 3.0)" --> SM
    SM -- "ACL<br/>(CarrierGatewayAdapter translates grams, product codes)" --> CAR
    SM -- "Published Language<br/>(domain events, async)" --> NOTIF
    SM -- "Published Language<br/>(domain events, async)" --> BILL
    IAM -- "Conformist<br/>(SM accepts IAM's roles)" --> SM

    style SM fill:#EFF6FF,stroke:#2563EB,stroke-width:3px
```

| Relationship | Pattern | Why this pattern |
|---|---|---|
| Shipment Mgmt -> Carrier API | **Anti-Corruption Layer** (downstream) | The carrier's model (grams, `SVC_ROAD` codes, one-line addresses, `ACCEPTED`/`REJECTED` strings) must not leak into our core. We cannot change it (third party). |
| Hub Ops -> Shipment Mgmt | **Open Host Service + Published Language** | Many scanner clients; one stable, versioned (`/api/v1`) OpenAPI contract instead of per-client integrations. |
| Shipment Mgmt -> Notification / Billing | **Published Language** (events), downstream **Conformist** | Consumers react to facts; Shipment Mgmt must not know who listens (no temporal coupling). |
| Rating & Tariffs -> Shipment Mgmt | **Customer / Supplier** | Tariffs change on the business's schedule; Shipment Mgmt only needs a `RateQuote`. Kept as a separate model so it can become its own service. |

## 3. Ubiquitous Language Glossary

### Aggregate, entities and value objects
- **Shipment** *(Aggregate Root)*: one consignment sent by one shipper from one sender address to one recipient
  address under one service level. Owns its parcels and tracking history. Lifecycle
  `DRAFT -> BOOKED -> IN_TRANSIT -> OUT_FOR_DELIVERY -> DELIVERED`, with exits `RETURNED_TO_SENDER` and `CANCELLED`.
  **Invariants:** max 20 parcels; parcels are frozen after booking; scans follow the lifecycle and are chronological;
  3 failed delivery attempts mean return to sender; cancellation only before pickup.
- **Parcel** *(entity local to the aggregate, immutable record)*: one physical box, identified by `ParcelId`.
  Has an **actual weight** and **dimensions**.
- **Tracking Number** *(VO)*: public reference `SLP` + 10 characters from an alphabet without `I O 0 1`
  (e.g. `SLP7K3M9Q2X4B`). Unguessable (32^10 combinations), safe to print on labels.
- **Service Level** *(enum)*: the product bought. `STANDARD` (road, parcels up to 31.5 kg), `EXPRESS` (air,
  next day, up to 31.5 kg) and `FREIGHT` (pallets up to 1,000 kg per piece, minimum 30 kg chargeable per shipment).
- **Weight** *(VO)*: mass in kg with gram precision, never negative.
- **Dimensions** *(VO)*: L x W x H in whole cm (1-400 per side).
- **Volumetric weight**: `L x W x H / 5000` kg. Bulky but light parcels occupy space that has to be paid for.
- **Chargeable weight**: `max(actual weight, volumetric weight)` per parcel, summed per shipment. **All prices are
  based on chargeable weight.**
- **Address** *(VO)*: street, city, postal code, ISO 3166-1 alpha-2 country.
- **Money** *(VO)*: non-negative amount (scale 2, HALF_EVEN) plus currency (default **MNT**). Mixed currencies are
  rejected.
- **Tracking Event / Scan / Checkpoint** *(VO)*: barcode scan `{scanType, location, occurredAt}`. Scan types:
  `PICKED_UP`, `HUB_ARRIVAL`, `HUB_DEPARTURE`, `OUT_FOR_DELIVERY`, `DELIVERY_FAILED`, `DELIVERED`.
- **Carrier Booking** *(VO)*: the line-haul carrier's answer to our pickup request. Either `CONFIRMED` (with
  carrier code and reference) or `PENDING_CONFIRMATION` (carrier unreachable or rejected; the shipment is booked
  with us and the pickup is queued).

### Pricing language (Rating & Tariffs)
- **Rate Quote**: itemised price (`PriceLine`s) for a service level and a chargeable weight. A quote is **stale**
  if the parcels changed after it was computed, and booking with a stale quote is rejected.
- **Base tariff**: per-service-level formula (Strategy). STANDARD: 5,000 + 1,200/kg. EXPRESS: 12,000 + 2,500/kg
  + 1,500 per parcel. FREIGHT: 900/kg with a 60,000 minimum.
- **Fuel surcharge**: percentage on the transport charge, set monthly by Finance (`logistics.pricing.fuel-surcharge-percent`).
- **Customs / cross-border fee**: flat fee when the origin and destination countries differ. It is not
  fuel-surcharged.

### Roles and actors
- **Shipper**: customer who creates, books and cancels shipments.
- **Recipient**: person receiving the shipment; uses anonymous public tracking.
- **Hub Operator / Courier**: records scans with a handheld scanner.
- **Line-haul Carrier**: subcontracted partner that performs pickups and long-distance legs.

### Lifecycle verbs
- **Book**: freeze parcels, fix the price, and request a carrier pickup.
- **Pickup**: first physical scan. After pickup the shipment can no longer be cancelled.
- **Delivery attempt**: an `OUT_FOR_DELIVERY` scan followed by `DELIVERED` or `DELIVERY_FAILED`.
- **Return to sender (RTS)**: terminal state after the 3rd failed delivery attempt.

### Domain events (published after the aggregate is saved, consumed asynchronously)
| Event | Raised when | Typical consumers |
|---|---|---|
| `ShipmentBookedEvent` | booking succeeds (contains price and chargeable weight) | Billing, Notification, Audit |
| `CarrierPickupRequestedEvent` | carrier answered (CONFIRMED or PENDING_CONFIRMATION) | Ops dashboard, retry job (planned), Audit |
| `ShipmentOutForDeliveryEvent` | `OUT_FOR_DELIVERY` scan | Notification ("arriving today") |
| `DeliveryAttemptFailedEvent` | `DELIVERY_FAILED` scan (contains attempt number) | Notification, Customer service |
| `ShipmentDeliveredEvent` | `DELIVERED` scan | Notification, Billing (proof of delivery) |
| `ShipmentReturnedToSenderEvent` | 3rd failed attempt | Notification, Billing (return fee) |
| `ShipmentCancelledEvent` | cancellation before pickup (flags whether a carrier pickup must be cancelled) | Billing (refund), Carrier integration |
