package com.architecture.capstone.domain.shipment;

import com.architecture.capstone.domain.shared.DomainException;

/** The referenced parcel is not part of this shipment. Mapped to HTTP 404. */
public class ParcelNotFoundException extends DomainException {
    public ParcelNotFoundException(ShipmentId shipmentId, ParcelId parcelId) {
        super("Parcel " + parcelId.value() + " is not part of shipment " + shipmentId);
    }
}
