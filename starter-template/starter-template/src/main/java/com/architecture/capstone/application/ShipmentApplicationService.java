package com.architecture.capstone.application;

import com.architecture.capstone.application.command.CreateShipmentCommand;
import com.architecture.capstone.application.command.ParcelData;
import com.architecture.capstone.application.command.RecordScanCommand;
import com.architecture.capstone.application.port.in.ManageShipmentUseCase;
import com.architecture.capstone.application.port.in.TrackShipmentUseCase;
import com.architecture.capstone.application.view.PublicTrackingView;
import com.architecture.capstone.application.view.ShipmentView;
import com.architecture.capstone.domain.port.CarrierGatewayPort;
import com.architecture.capstone.domain.port.DomainEventPublisherPort;
import com.architecture.capstone.domain.port.PickupRequest;
import com.architecture.capstone.domain.port.ShipmentRepositoryPort;
import com.architecture.capstone.domain.pricing.PricingContext;
import com.architecture.capstone.domain.pricing.PricingStrategyFactory;
import com.architecture.capstone.domain.pricing.RateQuote;
import com.architecture.capstone.domain.shipment.CarrierBooking;
import com.architecture.capstone.domain.shipment.ParcelId;
import com.architecture.capstone.domain.shipment.Shipment;
import com.architecture.capstone.domain.shipment.ShipmentId;
import com.architecture.capstone.domain.shipment.TrackingNumber;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;

/**
 * Application service: thin orchestration, no business rules. Every command follows the same script:
 * <pre>load aggregate -> call domain method -> save (optimistic lock) -> publish pulled events -> map to view</pre>
 * The remote carrier call in {@link #bookShipment(UUID)} happens OUTSIDE any database transaction
 * (the repository adapter opens a short transaction inside {@code save}), see ADR-0002 / ADR-0003.
 */
public final class ShipmentApplicationService implements ManageShipmentUseCase, TrackShipmentUseCase {

    private final ShipmentRepositoryPort repository;
    private final CarrierGatewayPort carrierGateway;
    private final DomainEventPublisherPort eventPublisher;
    private final PricingStrategyFactory pricingStrategies;
    private final Clock clock;
    private final RandomGenerator random;

    public ShipmentApplicationService(ShipmentRepositoryPort repository, CarrierGatewayPort carrierGateway,
                                      DomainEventPublisherPort eventPublisher, PricingStrategyFactory pricingStrategies,
                                      Clock clock, RandomGenerator random) {
        this.repository = Objects.requireNonNull(repository);
        this.carrierGateway = Objects.requireNonNull(carrierGateway);
        this.eventPublisher = Objects.requireNonNull(eventPublisher);
        this.pricingStrategies = Objects.requireNonNull(pricingStrategies);
        this.clock = Objects.requireNonNull(clock);
        this.random = Objects.requireNonNull(random);
    }

    @Override
    public ShipmentView createShipment(CreateShipmentCommand command) {
        Shipment.Builder builder = Shipment.builder()
                .id(ShipmentId.newId())
                .trackingNumber(TrackingNumber.generate(random))
                .sender(ShipmentMapper.toAddress(command.sender()))
                .recipient(ShipmentMapper.toAddress(command.recipient()))
                .serviceLevel(command.serviceLevel())
                .createdAt(clock.instant());
        command.parcels().stream().map(ShipmentMapper::toParcel).forEach(builder::parcel);
        Shipment shipment = builder.build();
        return saveAndPublish(shipment);
    }

    @Override
    public ShipmentView getShipment(UUID shipmentId) {
        return ShipmentMapper.toView(load(shipmentId));
    }

    @Override
    public ShipmentView addParcel(UUID shipmentId, ParcelData parcel) {
        return execute(shipmentId, s -> s.addParcel(ShipmentMapper.toParcel(parcel)));
    }

    @Override
    public void removeParcel(UUID shipmentId, UUID parcelId) {
        execute(shipmentId, s -> s.removeParcel(ParcelId.of(parcelId)));
    }

    @Override
    public ShipmentView bookShipment(UUID shipmentId) {
        Shipment shipment = load(shipmentId);
        Instant now = clock.instant();
        RateQuote quote = pricingStrategies.forServiceLevel(shipment.serviceLevel())
                .quote(PricingContext.forShipment(shipment));
        shipment.book(quote, now);
        // Remote call to the external carrier - guarded by a circuit breaker in the adapter; never throws.
        CarrierBooking carrierBooking = carrierGateway.requestPickup(PickupRequest.of(shipment));
        shipment.assignCarrier(carrierBooking, now);
        return saveAndPublish(shipment);
    }

    @Override
    public ShipmentView recordScan(UUID shipmentId, RecordScanCommand command) {
        Instant occurredAt = command.occurredAt() != null ? command.occurredAt() : clock.instant();
        return execute(shipmentId, s -> s.recordScan(command.scanType(), command.location(), occurredAt));
    }

    @Override
    public ShipmentView cancelShipment(UUID shipmentId, String reason) {
        return execute(shipmentId, s -> s.cancel(reason, clock.instant()));
    }

    @Override
    public PublicTrackingView track(String trackingNumber) {
        TrackingNumber number;
        try {
            number = new TrackingNumber(trackingNumber);
        } catch (IllegalArgumentException malformed) {
            // Same answer as "unknown" so that format probing reveals nothing.
            throw new ShipmentNotFoundException("tracking number " + trackingNumber);
        }
        return repository.findByTrackingNumber(number)
                .map(ShipmentMapper::toPublicView)
                .orElseThrow(() -> new ShipmentNotFoundException("tracking number " + number));
    }

    private ShipmentView execute(UUID shipmentId, Consumer<Shipment> behaviour) {
        Shipment shipment = load(shipmentId);
        behaviour.accept(shipment);
        return saveAndPublish(shipment);
    }

    private Shipment load(UUID shipmentId) {
        return repository.findById(ShipmentId.of(shipmentId))
                .orElseThrow(() -> new ShipmentNotFoundException("id " + shipmentId));
    }

    private ShipmentView saveAndPublish(Shipment shipment) {
        repository.save(shipment);
        eventPublisher.publish(shipment.pullDomainEvents());
        return ShipmentMapper.toView(shipment);
    }
}
