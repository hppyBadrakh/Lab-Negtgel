package com.architecture.capstone.domain.shipment;

import java.util.Objects;

/**
 * A physical box inside a shipment. Entity local to the Shipment aggregate (identified by {@link ParcelId}),
 * modelled as an immutable record: a parcel is replaced, never mutated.
 */
public record Parcel(ParcelId id, Weight actualWeight, Dimensions dimensions, String description) {

    public Parcel {
        Objects.requireNonNull(id, "parcel id is required");
        Objects.requireNonNull(actualWeight, "actual weight is required");
        Objects.requireNonNull(dimensions, "dimensions are required");
        if (actualWeight.isZero()) {
            throw new IllegalArgumentException("A parcel must weigh more than 0 kg");
        }
        description = description == null ? "" : description.trim();
        if (description.length() > 200) {
            throw new IllegalArgumentException("description must be at most 200 characters");
        }
    }

    public static Parcel of(Weight actualWeight, Dimensions dimensions, String description) {
        return new Parcel(ParcelId.newId(), actualWeight, dimensions, description);
    }

    /** Carriers bill the greater of actual and volumetric weight. */
    public Weight chargeableWeight() {
        return actualWeight.max(dimensions.volumetricWeight());
    }
}
