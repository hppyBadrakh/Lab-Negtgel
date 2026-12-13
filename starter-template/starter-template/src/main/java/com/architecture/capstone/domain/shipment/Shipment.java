package com.architecture.capstone.domain.shipment;

import com.architecture.capstone.domain.pricing.RateQuote;
import com.architecture.capstone.domain.shared.BusinessRuleViolationException;
import com.architecture.capstone.domain.shared.InvalidStateTransitionException;
import com.architecture.capstone.domain.shared.Money;
import com.architecture.capstone.domain.shipment.event.CarrierPickupRequestedEvent;
import com.architecture.capstone.domain.shipment.event.DeliveryAttemptFailedEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentBookedEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentCancelledEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentDeliveredEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentOutForDeliveryEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentReturnedToSenderEvent;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * <b>Aggregate Root</b> of the Shipment Management core domain.
 *
 * <p>Invariants enforced here (and only here):
 * <ol>
 *   <li>Parcels can only be added/removed while the shipment is a {@code DRAFT}; at most {@value #MAX_PARCELS}.</li>
 *   <li>Every parcel must respect its service level's weight limit (31.5 kg parcel network, 1000 kg freight).</li>
 *   <li>Booking requires at least one parcel, the service level's minimum chargeable weight, and a quote that
 *       matches the current parcels (no stale quotes).</li>
 *   <li>Scans must follow the lifecycle DRAFT &rarr; BOOKED &rarr; IN_TRANSIT &rarr; OUT_FOR_DELIVERY &rarr; DELIVERED
 *       and be recorded in chronological order.</li>
 *   <li>After {@value #MAX_DELIVERY_ATTEMPTS} failed delivery attempts the shipment is returned to sender.</li>
 *   <li>A shipment can only be cancelled before the courier has picked it up.</li>
 * </ol>
 * Every state change appends an immutable {@link ShipmentEvent}; the application layer publishes them after saving.
 */
public final class Shipment {

    public static final int MAX_PARCELS = 20;
    public static final int MAX_DELIVERY_ATTEMPTS = 3;
    private static final Set<ShipmentStatus> CANCELLABLE = EnumSet.of(ShipmentStatus.DRAFT, ShipmentStatus.BOOKED);

    private final ShipmentId id;
    private final TrackingNumber trackingNumber;
    private final Address sender;
    private final Address recipient;
    private final ServiceLevel serviceLevel;
    private final Instant createdAt;
    private final List<Parcel> parcels;
    private final List<TrackingEvent> trackingHistory;
    private final Long version;
    private ShipmentStatus status;
    private Money bookedPrice;
    private CarrierBooking carrierBooking;
    private int failedDeliveryAttempts;
    private String cancellationReason;

    private final List<ShipmentEvent> pendingEvents = new ArrayList<>();

    private Shipment(ShipmentId id, TrackingNumber trackingNumber, Address sender, Address recipient,
                     ServiceLevel serviceLevel, Instant createdAt, ShipmentStatus status, List<Parcel> parcels,
                     List<TrackingEvent> trackingHistory, Money bookedPrice, CarrierBooking carrierBooking,
                     int failedDeliveryAttempts, String cancellationReason, Long version) {
        this.id = Objects.requireNonNull(id, "id is required");
        this.trackingNumber = Objects.requireNonNull(trackingNumber, "trackingNumber is required");
        this.sender = Objects.requireNonNull(sender, "sender is required");
        this.recipient = Objects.requireNonNull(recipient, "recipient is required");
        this.serviceLevel = Objects.requireNonNull(serviceLevel, "serviceLevel is required");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.parcels = new ArrayList<>(parcels);
        this.trackingHistory = new ArrayList<>(trackingHistory);
        this.bookedPrice = bookedPrice;
        this.carrierBooking = carrierBooking;
        this.failedDeliveryAttempts = failedDeliveryAttempts;
        this.cancellationReason = cancellationReason;
        this.version = version;
    }

    // ------------------------------------------------------------------ creation (GoF Builder)

    public static Builder builder() {
        return new Builder();
    }

    /**
     * GoF <b>Builder</b> (creational): a new shipment has many required value objects and an optional list of
     * initial parcels. The builder gives a readable, order-independent construction API and funnels every initial
     * parcel through {@link Shipment#addParcel(Parcel)} so creation cannot bypass the aggregate's invariants.
     */
    public static final class Builder {
        private ShipmentId id = ShipmentId.newId();
        private TrackingNumber trackingNumber;
        private Address sender;
        private Address recipient;
        private ServiceLevel serviceLevel;
        private Instant createdAt;
        private final List<Parcel> initialParcels = new ArrayList<>();

        private Builder() {
        }

        public Builder id(ShipmentId id) {
            this.id = id;
            return this;
        }

        public Builder trackingNumber(TrackingNumber trackingNumber) {
            this.trackingNumber = trackingNumber;
            return this;
        }

        public Builder sender(Address sender) {
            this.sender = sender;
            return this;
        }

        public Builder recipient(Address recipient) {
            this.recipient = recipient;
            return this;
        }

        public Builder serviceLevel(ServiceLevel serviceLevel) {
            this.serviceLevel = serviceLevel;
            return this;
        }

        public Builder createdAt(Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder parcel(Parcel parcel) {
            this.initialParcels.add(Objects.requireNonNull(parcel, "parcel is required"));
            return this;
        }

        public Shipment build() {
            Shipment shipment = new Shipment(id, trackingNumber, sender, recipient, serviceLevel, createdAt,
                    ShipmentStatus.DRAFT, List.of(), List.of(), null, null, 0, null, null);
            initialParcels.forEach(shipment::addParcel);
            return shipment;
        }
    }

    // ------------------------------------------------------------------ persistence round-trip (Memento)

    /** Complete, immutable state of the aggregate - used only by persistence adapters. */
    public record Snapshot(ShipmentId id, TrackingNumber trackingNumber, Address sender, Address recipient,
                           ServiceLevel serviceLevel, Instant createdAt, ShipmentStatus status, List<Parcel> parcels,
                           List<TrackingEvent> trackingHistory, Money bookedPrice, CarrierBooking carrierBooking,
                           int failedDeliveryAttempts, String cancellationReason, Long version) {
        public Snapshot {
            parcels = List.copyOf(parcels);
            trackingHistory = List.copyOf(trackingHistory);
        }
    }

    public static Shipment restore(Snapshot s) {
        return new Shipment(s.id(), s.trackingNumber(), s.sender(), s.recipient(), s.serviceLevel(), s.createdAt(),
                s.status(), s.parcels(), s.trackingHistory(), s.bookedPrice(), s.carrierBooking(),
                s.failedDeliveryAttempts(), s.cancellationReason(), s.version());
    }

    public Snapshot snapshot() {
        return new Snapshot(id, trackingNumber, sender, recipient, serviceLevel, createdAt, status, parcels,
                trackingHistory, bookedPrice, carrierBooking, failedDeliveryAttempts, cancellationReason, version);
    }

    // ------------------------------------------------------------------ commands

    public void addParcel(Parcel parcel) {
        Objects.requireNonNull(parcel, "parcel is required");
        requireStatus(ShipmentStatus.DRAFT, "add parcels");
        if (parcels.size() >= MAX_PARCELS) {
            throw new BusinessRuleViolationException("A shipment holds at most " + MAX_PARCELS + " parcels");
        }
        if (!serviceLevel.accepts(parcel)) {
            throw new BusinessRuleViolationException("Parcel weighs " + parcel.actualWeight() + " but " + serviceLevel
                    + " accepts at most " + serviceLevel.maxParcelWeight() + " per parcel");
        }
        if (parcels.stream().anyMatch(p -> p.id().equals(parcel.id()))) {
            throw new BusinessRuleViolationException("Parcel " + parcel.id().value() + " is already on this shipment");
        }
        parcels.add(parcel);
    }

    public void removeParcel(ParcelId parcelId) {
        requireStatus(ShipmentStatus.DRAFT, "remove parcels");
        boolean removed = parcels.removeIf(p -> p.id().equals(parcelId));
        if (!removed) {
            throw new ParcelNotFoundException(id, parcelId);
        }
    }

    public void book(RateQuote quote, Instant at) {
        Objects.requireNonNull(quote, "quote is required");
        requireStatus(ShipmentStatus.DRAFT, "book");
        if (parcels.isEmpty()) {
            throw new BusinessRuleViolationException("Cannot book a shipment without parcels");
        }
        Weight chargeable = totalChargeableWeight();
        if (chargeable.isLessThan(serviceLevel.minShipmentChargeableWeight())) {
            throw new BusinessRuleViolationException(serviceLevel + " requires at least "
                    + serviceLevel.minShipmentChargeableWeight() + " chargeable weight, shipment has " + chargeable);
        }
        if (quote.serviceLevel() != serviceLevel || quote.chargeableWeight().compareTo(chargeable) != 0) {
            throw new BusinessRuleViolationException("Quote is stale: it does not match the shipment's current parcels");
        }
        this.bookedPrice = quote.total();
        this.status = ShipmentStatus.BOOKED;
        pendingEvents.add(new ShipmentBookedEvent(UUID.randomUUID(), id, trackingNumber, serviceLevel, chargeable,
                bookedPrice, at));
    }

    /** Records the line-haul carrier's answer. A PENDING booking may later be replaced by a CONFIRMED one. */
    public void assignCarrier(CarrierBooking booking, Instant at) {
        Objects.requireNonNull(booking, "carrier booking is required");
        requireStatus(ShipmentStatus.BOOKED, "assign a carrier");
        if (carrierBooking != null && carrierBooking.isConfirmed()) {
            throw new BusinessRuleViolationException("Carrier pickup is already confirmed (" + carrierBooking.carrierReference() + ")");
        }
        this.carrierBooking = booking;
        pendingEvents.add(new CarrierPickupRequestedEvent(UUID.randomUUID(), id, trackingNumber, booking.status(),
                booking.carrierReference(), at));
    }

    public void recordScan(ScanType scanType, String location, Instant occurredAt) {
        TrackingEvent scan = new TrackingEvent(scanType, location, occurredAt);
        lastScan().ifPresent(previous -> {
            if (occurredAt.isBefore(previous.occurredAt())) {
                throw new BusinessRuleViolationException("Scan at " + occurredAt
                        + " is older than the last recorded scan at " + previous.occurredAt());
            }
        });
        switch (scanType) {
            case PICKED_UP -> {
                requireStatus(ShipmentStatus.BOOKED, "record a pickup");
                status = ShipmentStatus.IN_TRANSIT;
            }
            case HUB_ARRIVAL, HUB_DEPARTURE -> requireStatus(ShipmentStatus.IN_TRANSIT, "record a hub scan");
            case OUT_FOR_DELIVERY -> {
                requireStatus(ShipmentStatus.IN_TRANSIT, "send out for delivery");
                status = ShipmentStatus.OUT_FOR_DELIVERY;
                pendingEvents.add(new ShipmentOutForDeliveryEvent(UUID.randomUUID(), id, trackingNumber, scan.location(), occurredAt));
            }
            case DELIVERY_FAILED -> {
                requireStatus(ShipmentStatus.OUT_FOR_DELIVERY, "record a failed delivery");
                failedDeliveryAttempts++;
                pendingEvents.add(new DeliveryAttemptFailedEvent(UUID.randomUUID(), id, trackingNumber, failedDeliveryAttempts, occurredAt));
                if (failedDeliveryAttempts >= MAX_DELIVERY_ATTEMPTS) {
                    status = ShipmentStatus.RETURNED_TO_SENDER;
                    pendingEvents.add(new ShipmentReturnedToSenderEvent(UUID.randomUUID(), id, trackingNumber, failedDeliveryAttempts, occurredAt));
                } else {
                    status = ShipmentStatus.IN_TRANSIT;
                }
            }
            case DELIVERED -> {
                requireStatus(ShipmentStatus.OUT_FOR_DELIVERY, "record a delivery");
                status = ShipmentStatus.DELIVERED;
                pendingEvents.add(new ShipmentDeliveredEvent(UUID.randomUUID(), id, trackingNumber, scan.location(), occurredAt));
            }
        }
        trackingHistory.add(scan);
    }

    public void cancel(String reason, Instant at) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A cancellation reason is required");
        }
        if (!CANCELLABLE.contains(status)) {
            throw new InvalidStateTransitionException("Cannot cancel shipment " + trackingNumber + " in status " + status
                    + " - only DRAFT or BOOKED shipments (not yet picked up) can be cancelled");
        }
        boolean carrierWasRequested = carrierBooking != null;
        this.status = ShipmentStatus.CANCELLED;
        this.cancellationReason = reason.trim();
        pendingEvents.add(new ShipmentCancelledEvent(UUID.randomUUID(), id, trackingNumber, cancellationReason,
                carrierWasRequested, at));
    }

    /** Hands the recorded events to the caller exactly once. */
    public List<ShipmentEvent> pullDomainEvents() {
        List<ShipmentEvent> events = List.copyOf(pendingEvents);
        pendingEvents.clear();
        return events;
    }

    // ------------------------------------------------------------------ queries

    public Weight totalChargeableWeight() {
        return parcels.stream().map(Parcel::chargeableWeight).reduce(Weight.ZERO, Weight::plus);
    }

    public Weight totalActualWeight() {
        return parcels.stream().map(Parcel::actualWeight).reduce(Weight.ZERO, Weight::plus);
    }

    private Optional<TrackingEvent> lastScan() {
        return trackingHistory.isEmpty() ? Optional.empty() : Optional.of(trackingHistory.get(trackingHistory.size() - 1));
    }

    private void requireStatus(ShipmentStatus required, String action) {
        if (status != required) {
            throw new InvalidStateTransitionException("Cannot " + action + " for shipment " + trackingNumber
                    + ": status is " + status + ", expected " + required);
        }
    }

    public ShipmentId id() { return id; }
    public TrackingNumber trackingNumber() { return trackingNumber; }
    public Address sender() { return sender; }
    public Address recipient() { return recipient; }
    public ServiceLevel serviceLevel() { return serviceLevel; }
    public Instant createdAt() { return createdAt; }
    public ShipmentStatus status() { return status; }
    public List<Parcel> parcels() { return Collections.unmodifiableList(parcels); }
    public List<TrackingEvent> trackingHistory() { return Collections.unmodifiableList(trackingHistory); }
    public Optional<Money> bookedPrice() { return Optional.ofNullable(bookedPrice); }
    public Optional<CarrierBooking> carrierBooking() { return Optional.ofNullable(carrierBooking); }
    public int failedDeliveryAttempts() { return failedDeliveryAttempts; }
    public Optional<String> cancellationReason() { return Optional.ofNullable(cancellationReason); }
    public Long version() { return version; }
}
