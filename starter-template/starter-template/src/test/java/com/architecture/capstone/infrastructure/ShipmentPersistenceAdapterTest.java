package com.architecture.capstone.infrastructure;

import static com.architecture.capstone.domain.ShipmentFixtures.T0;
import static com.architecture.capstone.domain.ShipmentFixtures.draft;
import static com.architecture.capstone.domain.ShipmentFixtures.mediumBox;
import static com.architecture.capstone.domain.ShipmentFixtures.parcelOf;
import static com.architecture.capstone.domain.ShipmentFixtures.pricing;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.architecture.capstone.domain.port.ShipmentRepositoryPort;
import com.architecture.capstone.domain.pricing.PricingContext;
import com.architecture.capstone.domain.shipment.CarrierBooking;
import com.architecture.capstone.domain.shipment.ScanType;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.Shipment;
import com.architecture.capstone.domain.shipment.ShipmentId;
import java.security.SecureRandom;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;

/** Repository adapter against the real Flyway schema (H2): mapping fidelity and optimistic locking. */
@SpringBootTest
class ShipmentPersistenceAdapterTest {

    @Autowired
    ShipmentRepositoryPort repository;

    private Shipment newShipment() {
        return draft(ServiceLevel.STANDARD)
                .trackingNumber(com.architecture.capstone.domain.shipment.TrackingNumber.generate(new SecureRandom()))
                .parcel(mediumBox()).build();
    }

    @Test
    void aggregate_survives_a_database_round_trip_unchanged() {
        Shipment s = newShipment();
        s.book(pricing().forServiceLevel(s.serviceLevel()).quote(PricingContext.forShipment(s)), T0);
        s.assignCarrier(CarrierBooking.confirmed("MNX", "MNX-1"), T0);
        s.recordScan(ScanType.PICKED_UP, "Ulaanbaatar", T0.plusSeconds(60));
        repository.save(s);

        Shipment loaded = repository.findById(s.id()).orElseThrow();
        assertThat(loaded.version()).isZero();
        Shipment.Snapshot expected = s.snapshot();
        Shipment.Snapshot actual = loaded.snapshot();
        assertThat(actual).usingRecursiveComparison().ignoringFields("version").isEqualTo(expected);
        assertThat(repository.findByTrackingNumber(s.trackingNumber())).isPresent();
        assertThat(repository.findById(ShipmentId.newId())).isEmpty();
    }

    @Test
    void concurrent_modification_of_the_same_version_is_rejected() {
        Shipment s = newShipment();
        repository.save(s);

        Shipment clerkA = repository.findById(s.id()).orElseThrow();
        Shipment clerkB = repository.findById(s.id()).orElseThrow();

        clerkA.addParcel(parcelOf("1"));
        repository.save(clerkA);                     // version 0 -> 1

        clerkB.addParcel(parcelOf("2"));             // still holds version 0
        assertThatThrownBy(() -> repository.save(clerkB)).isInstanceOf(OptimisticLockingFailureException.class);

        assertThat(repository.findById(s.id()).orElseThrow().parcels()).hasSize(2);
    }
}
