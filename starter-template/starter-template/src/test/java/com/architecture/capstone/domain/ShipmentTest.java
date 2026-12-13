package com.architecture.capstone.domain;

import static com.architecture.capstone.domain.ShipmentFixtures.T0;
import static com.architecture.capstone.domain.ShipmentFixtures.draft;
import static com.architecture.capstone.domain.ShipmentFixtures.mediumBox;
import static com.architecture.capstone.domain.ShipmentFixtures.parcelOf;
import static com.architecture.capstone.domain.ShipmentFixtures.pricing;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.architecture.capstone.domain.pricing.PricingContext;
import com.architecture.capstone.domain.pricing.RateQuote;
import com.architecture.capstone.domain.shared.BusinessRuleViolationException;
import com.architecture.capstone.domain.shared.InvalidStateTransitionException;
import com.architecture.capstone.domain.shipment.CarrierBooking;
import com.architecture.capstone.domain.shipment.ParcelId;
import com.architecture.capstone.domain.shipment.ParcelNotFoundException;
import com.architecture.capstone.domain.shipment.ScanType;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.Shipment;
import com.architecture.capstone.domain.shipment.ShipmentStatus;
import com.architecture.capstone.domain.shipment.Weight;
import com.architecture.capstone.domain.shipment.event.CarrierPickupRequestedEvent;
import com.architecture.capstone.domain.shipment.event.DeliveryAttemptFailedEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentBookedEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentCancelledEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentDeliveredEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentOutForDeliveryEvent;
import com.architecture.capstone.domain.shipment.event.ShipmentReturnedToSenderEvent;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Pure domain unit tests: no Spring context, no database - run in milliseconds. */
class ShipmentTest {

    private static RateQuote quoteFor(Shipment s) {
        return pricing().forServiceLevel(s.serviceLevel()).quote(PricingContext.forShipment(s));
    }

    private static Shipment bookedShipment() {
        Shipment s = draft(ServiceLevel.STANDARD).parcel(mediumBox()).build();
        s.book(quoteFor(s), T0);
        s.assignCarrier(CarrierBooking.confirmed("MNX", "MNX-123"), T0);
        s.pullDomainEvents();
        return s;
    }

    @Nested
    class Creation {
        @Test
        void builder_creates_a_draft_and_routes_initial_parcels_through_invariants() {
            Shipment s = draft(ServiceLevel.STANDARD).parcel(mediumBox()).parcel(parcelOf("2")).build();
            assertThat(s.status()).isEqualTo(ShipmentStatus.DRAFT);
            assertThat(s.parcels()).hasSize(2);
            assertThat(s.totalChargeableWeight()).isEqualTo(Weight.ofKilograms("6.8"));
            assertThat(s.version()).isNull();

            assertThatThrownBy(() -> draft(ServiceLevel.STANDARD).parcel(parcelOf("40")).build())
                    .isInstanceOf(BusinessRuleViolationException.class).hasMessageContaining("31.5");
        }

        @Test
        void builder_requires_mandatory_value_objects() {
            assertThatThrownBy(() -> Shipment.builder().serviceLevel(ServiceLevel.STANDARD).build())
                    .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class Parcels {
        @Test
        void parcel_service_rejects_parcels_over_31_5_kg_but_freight_accepts_them() {
            Shipment parcelService = draft(ServiceLevel.EXPRESS).build();
            assertThatThrownBy(() -> parcelService.addParcel(parcelOf("31.6")))
                    .isInstanceOf(BusinessRuleViolationException.class);

            Shipment freight = draft(ServiceLevel.FREIGHT).build();
            freight.addParcel(parcelOf("250"));
            assertThat(freight.parcels()).hasSize(1);
        }

        @Test
        void a_shipment_holds_at_most_20_parcels() {
            Shipment s = draft(ServiceLevel.STANDARD).build();
            for (int i = 0; i < Shipment.MAX_PARCELS; i++) {
                s.addParcel(parcelOf("1"));
            }
            assertThatThrownBy(() -> s.addParcel(parcelOf("1")))
                    .isInstanceOf(BusinessRuleViolationException.class).hasMessageContaining("20");
        }

        @Test
        void removing_an_unknown_parcel_fails_with_not_found() {
            Shipment s = draft(ServiceLevel.STANDARD).parcel(mediumBox()).build();
            assertThatThrownBy(() -> s.removeParcel(ParcelId.newId())).isInstanceOf(ParcelNotFoundException.class);
            s.removeParcel(s.parcels().get(0).id());
            assertThat(s.parcels()).isEmpty();
        }

        @Test
        void parcels_are_frozen_once_the_shipment_is_booked() {
            Shipment s = bookedShipment();
            assertThatThrownBy(() -> s.addParcel(parcelOf("1"))).isInstanceOf(InvalidStateTransitionException.class);
            assertThatThrownBy(() -> s.removeParcel(s.parcels().get(0).id())).isInstanceOf(InvalidStateTransitionException.class);
        }
    }

    @Nested
    class Booking {
        @Test
        void booking_fixes_the_price_and_emits_ShipmentBookedEvent() {
            Shipment s = draft(ServiceLevel.STANDARD).parcel(mediumBox()).build();
            s.book(quoteFor(s), T0);

            assertThat(s.status()).isEqualTo(ShipmentStatus.BOOKED);
            assertThat(s.bookedPrice()).hasValueSatisfying(p -> assertThat(p.amount()).isEqualByComparingTo("11836.00"));
            List<ShipmentEvent> events = s.pullDomainEvents();
            assertThat(events).singleElement().isInstanceOfSatisfying(ShipmentBookedEvent.class, e -> {
                assertThat(e.shipmentId()).isEqualTo(s.id());
                assertThat(e.chargeableWeight()).isEqualTo(Weight.ofKilograms("4.8"));
                assertThat(e.occurredAt()).isEqualTo(T0);
            });
            assertThat(s.pullDomainEvents()).as("events are handed out exactly once").isEmpty();
        }

        @Test
        void an_empty_shipment_cannot_be_booked() {
            Shipment s = draft(ServiceLevel.STANDARD).build();
            Shipment other = draft(ServiceLevel.STANDARD).parcel(mediumBox()).build();
            assertThatThrownBy(() -> s.book(quoteFor(other), T0))
                    .isInstanceOf(BusinessRuleViolationException.class).hasMessageContaining("without parcels");
        }

        @Test
        void a_stale_quote_is_rejected() {
            Shipment s = draft(ServiceLevel.STANDARD).parcel(mediumBox()).build();
            RateQuote quote = quoteFor(s);
            s.addParcel(parcelOf("3"));
            assertThatThrownBy(() -> s.book(quote, T0))
                    .isInstanceOf(BusinessRuleViolationException.class).hasMessageContaining("stale");
        }

        @Test
        void freight_requires_30_kg_minimum_chargeable_weight() {
            Shipment s = draft(ServiceLevel.FREIGHT).parcel(parcelOf("12")).build();
            assertThatThrownBy(() -> s.book(quoteFor(s), T0))
                    .isInstanceOf(BusinessRuleViolationException.class).hasMessageContaining("30");
        }

        @Test
        void a_pending_carrier_booking_can_later_be_confirmed_but_not_vice_versa() {
            Shipment s = draft(ServiceLevel.STANDARD).parcel(mediumBox()).build();
            s.book(quoteFor(s), T0);
            s.assignCarrier(CarrierBooking.pending("carrier down"), T0);
            s.assignCarrier(CarrierBooking.confirmed("MNX", "MNX-1"), T0.plusSeconds(60));
            assertThat(s.pullDomainEvents()).filteredOn(CarrierPickupRequestedEvent.class::isInstance).hasSize(2);
            assertThatThrownBy(() -> s.assignCarrier(CarrierBooking.confirmed("MNX", "MNX-2"), T0))
                    .isInstanceOf(BusinessRuleViolationException.class);
        }

        @Test
        void a_draft_cannot_be_assigned_a_carrier() {
            Shipment s = draft(ServiceLevel.STANDARD).parcel(mediumBox()).build();
            assertThatThrownBy(() -> s.assignCarrier(CarrierBooking.pending("x"), T0))
                    .isInstanceOf(InvalidStateTransitionException.class);
        }
    }

    @Nested
    class Tracking {
        @Test
        void happy_path_from_pickup_to_delivery() {
            Shipment s = bookedShipment();
            s.recordScan(ScanType.PICKED_UP, "Ulaanbaatar", T0.plus(Duration.ofHours(1)));
            s.recordScan(ScanType.HUB_ARRIVAL, "UB Central Hub", T0.plus(Duration.ofHours(2)));
            s.recordScan(ScanType.HUB_DEPARTURE, "UB Central Hub", T0.plus(Duration.ofHours(3)));
            s.recordScan(ScanType.OUT_FOR_DELIVERY, "Darkhan Depot", T0.plus(Duration.ofHours(9)));
            s.recordScan(ScanType.DELIVERED, "Darkhan", T0.plus(Duration.ofHours(11)));

            assertThat(s.status()).isEqualTo(ShipmentStatus.DELIVERED);
            assertThat(s.trackingHistory()).hasSize(5);
            assertThat(s.pullDomainEvents()).extracting(Object::getClass).map(Class::getSimpleName)
                    .containsExactly("ShipmentOutForDeliveryEvent", "ShipmentDeliveredEvent");
        }

        @Test
        void scans_must_respect_the_lifecycle() {
            Shipment draft = draft(ServiceLevel.STANDARD).parcel(mediumBox()).build();
            assertThatThrownBy(() -> draft.recordScan(ScanType.PICKED_UP, "UB", T0))
                    .isInstanceOf(InvalidStateTransitionException.class);

            Shipment booked = bookedShipment();
            assertThatThrownBy(() -> booked.recordScan(ScanType.DELIVERED, "Darkhan", T0))
                    .isInstanceOf(InvalidStateTransitionException.class);
        }

        @Test
        void scans_must_be_chronological() {
            Shipment s = bookedShipment();
            s.recordScan(ScanType.PICKED_UP, "Ulaanbaatar", T0.plus(Duration.ofHours(5)));
            assertThatThrownBy(() -> s.recordScan(ScanType.HUB_ARRIVAL, "Hub", T0.plus(Duration.ofHours(4))))
                    .isInstanceOf(BusinessRuleViolationException.class).hasMessageContaining("older");
        }

        @Test
        void third_failed_delivery_attempt_returns_the_shipment_to_sender() {
            Shipment s = bookedShipment();
            Instant[] clock = {T0};
            Supplier<Instant> next = () -> clock[0] = clock[0].plusSeconds(3600);
            s.recordScan(ScanType.PICKED_UP, "UB", next.get());
            for (int attempt = 1; attempt <= Shipment.MAX_DELIVERY_ATTEMPTS; attempt++) {
                s.recordScan(ScanType.OUT_FOR_DELIVERY, "Darkhan Depot", next.get());
                s.recordScan(ScanType.DELIVERY_FAILED, "Darkhan", next.get());
            }
            assertThat(s.status()).isEqualTo(ShipmentStatus.RETURNED_TO_SENDER);
            assertThat(s.failedDeliveryAttempts()).isEqualTo(3);
            List<ShipmentEvent> events = s.pullDomainEvents();
            assertThat(events).filteredOn(DeliveryAttemptFailedEvent.class::isInstance).hasSize(3);
            assertThat(events).last().isInstanceOf(ShipmentReturnedToSenderEvent.class);
            assertThat(events).filteredOn(ShipmentOutForDeliveryEvent.class::isInstance).hasSize(3);
            assertThat(events).noneMatch(ShipmentDeliveredEvent.class::isInstance);
        }
    }

    @Nested
    class Cancellation {
        @Test
        void booked_shipment_can_be_cancelled_before_pickup() {
            Shipment s = bookedShipment();
            s.cancel("Customer changed their mind", T0);
            assertThat(s.status()).isEqualTo(ShipmentStatus.CANCELLED);
            assertThat(s.pullDomainEvents()).singleElement().isInstanceOfSatisfying(ShipmentCancelledEvent.class,
                    e -> assertThat(e.carrierPickupWasRequested()).isTrue());
        }

        @Test
        void picked_up_shipment_cannot_be_cancelled() {
            Shipment s = bookedShipment();
            s.recordScan(ScanType.PICKED_UP, "UB", T0.plusSeconds(60));
            assertThatThrownBy(() -> s.cancel("too late", T0.plusSeconds(120)))
                    .isInstanceOf(InvalidStateTransitionException.class).hasMessageContaining("IN_TRANSIT");
        }

        @Test
        void cancellation_needs_a_reason() {
            Shipment s = draft(ServiceLevel.STANDARD).build();
            assertThatThrownBy(() -> s.cancel("  ", T0)).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void snapshot_and_restore_round_trip_preserves_all_state() {
        Shipment s = bookedShipment();
        s.recordScan(ScanType.PICKED_UP, "UB", T0.plusSeconds(60));
        Shipment restored = Shipment.restore(s.snapshot());
        assertThat(restored.snapshot()).isEqualTo(s.snapshot());
        assertThat(restored.pullDomainEvents()).isEmpty();
    }
}
