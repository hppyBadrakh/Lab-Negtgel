package com.architecture.capstone.application;

import static com.architecture.capstone.domain.ShipmentFixtures.T0;
import static com.architecture.capstone.domain.ShipmentFixtures.pricing;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.architecture.capstone.application.command.AddressData;
import com.architecture.capstone.application.command.CreateShipmentCommand;
import com.architecture.capstone.application.command.ParcelData;
import com.architecture.capstone.application.command.QuoteCommand;
import com.architecture.capstone.application.command.RecordScanCommand;
import com.architecture.capstone.application.view.PublicTrackingView;
import com.architecture.capstone.application.view.ShipmentView;
import com.architecture.capstone.domain.port.CarrierGatewayPort;
import com.architecture.capstone.domain.port.DomainEventPublisherPort;
import com.architecture.capstone.domain.port.PickupRequest;
import com.architecture.capstone.domain.port.ShipmentRepositoryPort;
import com.architecture.capstone.domain.shared.DomainEvent;
import com.architecture.capstone.domain.shipment.CarrierBooking;
import com.architecture.capstone.domain.shipment.CarrierBookingStatus;
import com.architecture.capstone.domain.shipment.ScanType;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.Shipment;
import com.architecture.capstone.domain.shipment.ShipmentId;
import com.architecture.capstone.domain.shipment.ShipmentStatus;
import com.architecture.capstone.domain.shipment.TrackingNumber;
import com.architecture.capstone.domain.shipment.event.CarrierPickupRequestedEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentBookedEvent;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Use-case tests with hand-written fakes for every port: proves the hexagon runs without any framework. */
class ShipmentApplicationServiceTest {

    static final class InMemoryRepository implements ShipmentRepositoryPort {
        final Map<ShipmentId, Shipment.Snapshot> store = new HashMap<>();

        @Override
        public void save(Shipment shipment) {
            store.put(shipment.id(), shipment.snapshot());
        }

        @Override
        public Optional<Shipment> findById(ShipmentId id) {
            return Optional.ofNullable(store.get(id)).map(Shipment::restore);
        }

        @Override
        public Optional<Shipment> findByTrackingNumber(TrackingNumber number) {
            return store.values().stream().filter(s -> s.trackingNumber().equals(number)).findFirst().map(Shipment::restore);
        }
    }

    static final class RecordingPublisher implements DomainEventPublisherPort {
        final List<DomainEvent> published = new ArrayList<>();

        @Override
        public void publish(List<? extends DomainEvent> events) {
            published.addAll(events);
        }
    }

    final InMemoryRepository repository = new InMemoryRepository();
    final RecordingPublisher publisher = new RecordingPublisher();
    final List<PickupRequest> pickupRequests = new ArrayList<>();
    CarrierGatewayPort carrier = request -> {
        pickupRequests.add(request);
        return CarrierBooking.confirmed("MNX", "MNX-42");
    };

    ShipmentApplicationService service() {
        return new ShipmentApplicationService(repository, r -> carrier.requestPickup(r), publisher, pricing(),
                Clock.fixed(T0, ZoneOffset.UTC), new Random(7));
    }

    static CreateShipmentCommand createCommand(ServiceLevel level) {
        return new CreateShipmentCommand(
                new AddressData("Peace Avenue 17", "Ulaanbaatar", "14200", "MN"),
                new AddressData("Central Street 5", "Darkhan", "45000", "MN"),
                level,
                List.of(new ParcelData(new BigDecimal("4.2"), 40, 30, 20, "Books")));
    }

    @Test
    void create_then_book_prices_the_shipment_requests_pickup_and_publishes_events() {
        ShipmentApplicationService service = service();
        ShipmentView created = service.createShipment(createCommand(ServiceLevel.STANDARD));
        assertThat(created.status()).isEqualTo(ShipmentStatus.DRAFT);
        assertThat(created.createdAt()).isEqualTo(T0);

        ShipmentView booked = service.bookShipment(created.shipmentId());

        assertThat(booked.status()).isEqualTo(ShipmentStatus.BOOKED);
        assertThat(booked.bookedPrice().amount()).isEqualByComparingTo("11836.00");
        assertThat(booked.carrierBooking().status()).isEqualTo(CarrierBookingStatus.CONFIRMED);
        assertThat(pickupRequests).singleElement().satisfies(r -> {
            assertThat(r.trackingNumber().value()).isEqualTo(created.trackingNumber());
            assertThat(r.parcelCount()).isEqualTo(1);
        });
        assertThat(publisher.published).hasExactlyElementsOfTypes(ShipmentBookedEvent.class, CarrierPickupRequestedEvent.class);
    }

    @Test
    void booking_still_succeeds_in_degraded_mode_when_carrier_answers_pending() {
        carrier = request -> CarrierBooking.pending("Carrier temporarily unavailable");
        ShipmentApplicationService service = service();
        UUID id = service.createShipment(createCommand(ServiceLevel.EXPRESS)).shipmentId();

        ShipmentView booked = service.bookShipment(id);

        assertThat(booked.status()).isEqualTo(ShipmentStatus.BOOKED);
        assertThat(booked.carrierBooking().status()).isEqualTo(CarrierBookingStatus.PENDING_CONFIRMATION);
    }

    @Test
    void scans_without_timestamp_use_the_server_clock_and_public_view_hides_pii() {
        ShipmentApplicationService service = service();
        ShipmentView created = service.createShipment(createCommand(ServiceLevel.STANDARD));
        service.bookShipment(created.shipmentId());
        service.recordScan(created.shipmentId(), new RecordScanCommand(ScanType.PICKED_UP, "Ulaanbaatar", null));

        PublicTrackingView view = service.track(created.trackingNumber().toLowerCase());
        assertThat(view.status()).isEqualTo(ShipmentStatus.IN_TRANSIT);
        assertThat(view.events()).singleElement().satisfies(e -> assertThat(e.occurredAt()).isEqualTo(T0));
        assertThat(view.destinationCity()).isEqualTo("Darkhan");
        assertThat(view.toString()).doesNotContain("Central Street 5", "45000", "Peace Avenue");
    }

    @Test
    void unknown_and_malformed_identifiers_are_reported_as_not_found() {
        ShipmentApplicationService service = service();
        assertThatThrownBy(() -> service.getShipment(UUID.randomUUID())).isInstanceOf(ShipmentNotFoundException.class);
        assertThatThrownBy(() -> service.track("not-a-tracking-number")).isInstanceOf(ShipmentNotFoundException.class);
        assertThatThrownBy(() -> service.track("SLP23456789AB")).isInstanceOf(ShipmentNotFoundException.class);
    }

    @Test
    void quote_uses_the_same_pricing_pipeline_as_booking() {
        QuoteApplicationService quotes = new QuoteApplicationService(pricing());
        var quote = quotes.quote(new QuoteCommand(ServiceLevel.STANDARD, "mn", "cn",
                List.of(new ParcelData(new BigDecimal("4.2"), 40, 30, 20, null))));
        assertThat(quote.total()).isEqualByComparingTo("31836.00");
        assertThat(quote.currency()).isEqualTo("MNT");
    }
}
