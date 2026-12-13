package com.architecture.capstone.domain.shipment;

import java.util.Objects;
import java.util.UUID;

/** Local identity of a parcel inside its shipment. */
public record ParcelId(UUID value) {
    public ParcelId {
        Objects.requireNonNull(value, "parcel id is required");
    }

    public static ParcelId newId() {
        return new ParcelId(UUID.randomUUID());
    }

    public static ParcelId of(UUID value) {
        return new ParcelId(value);
    }
}
