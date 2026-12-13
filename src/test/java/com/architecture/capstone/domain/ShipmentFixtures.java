package com.architecture.capstone.domain;

import com.architecture.capstone.domain.pricing.PricingPolicy;
import com.architecture.capstone.domain.pricing.PricingStrategyFactory;
import com.architecture.capstone.domain.shared.Money;
import com.architecture.capstone.domain.shipment.Address;
import com.architecture.capstone.domain.shipment.Dimensions;
import com.architecture.capstone.domain.shipment.Parcel;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.Shipment;
import com.architecture.capstone.domain.shipment.TrackingNumber;
import com.architecture.capstone.domain.shipment.Weight;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.Random;

/** Shared test data builders (Object Mother). */
public final class ShipmentFixtures {

    public static final Currency MNT = Currency.getInstance("MNT");
    public static final Instant T0 = Instant.parse("2026-12-01T08:00:00Z");
    public static final Address ULAANBAATAR = new Address("Peace Avenue 17", "Ulaanbaatar", "14200", "MN");
    public static final Address DARKHAN = new Address("Central Street 5", "Darkhan", "45000", "MN");
    public static final Address BEIJING = new Address("Chang'an Avenue 1", "Beijing", "100000", "CN");

    private ShipmentFixtures() {
    }

    /** 10 % fuel, 20 000 MNT customs fee - round numbers for hand-checkable expectations. */
    public static PricingStrategyFactory pricing() {
        return new PricingStrategyFactory(new PricingPolicy(MNT, new BigDecimal("10"), new Money(new BigDecimal("20000"), MNT)));
    }

    /** 4.2 kg actual, 40x30x20 cm = 4.8 kg volumetric -> 4.8 kg chargeable. */
    public static Parcel mediumBox() {
        return Parcel.of(Weight.ofKilograms("4.2"), new Dimensions(40, 30, 20), "Books");
    }

    public static Parcel parcelOf(String kg) {
        return Parcel.of(Weight.ofKilograms(kg), new Dimensions(10, 10, 10), "Item");
    }

    public static Shipment.Builder draft(ServiceLevel level) {
        return Shipment.builder()
                .trackingNumber(TrackingNumber.generate(new Random(42)))
                .sender(ULAANBAATAR)
                .recipient(DARKHAN)
                .serviceLevel(level)
                .createdAt(T0);
    }
}
