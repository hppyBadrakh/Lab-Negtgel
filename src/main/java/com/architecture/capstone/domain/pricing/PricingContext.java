package com.architecture.capstone.domain.pricing;

import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.Shipment;
import com.architecture.capstone.domain.shipment.Weight;
import java.util.Objects;

/** Everything a pricing strategy needs to know - deliberately not the whole aggregate. */
public record PricingContext(ServiceLevel serviceLevel, Weight chargeableWeight, int parcelCount,
                             String originCountry, String destinationCountry) {

    public PricingContext {
        Objects.requireNonNull(serviceLevel, "serviceLevel is required");
        Objects.requireNonNull(chargeableWeight, "chargeableWeight is required");
        Objects.requireNonNull(originCountry, "originCountry is required");
        Objects.requireNonNull(destinationCountry, "destinationCountry is required");
        if (parcelCount < 1) {
            throw new IllegalArgumentException("At least one parcel is required for a quote");
        }
    }

    public static PricingContext forShipment(Shipment shipment) {
        return new PricingContext(shipment.serviceLevel(), shipment.totalChargeableWeight(), shipment.parcels().size(),
                shipment.sender().countryCode(), shipment.recipient().countryCode());
    }

    public boolean isCrossBorder() {
        return !originCountry.equals(destinationCountry);
    }
}
