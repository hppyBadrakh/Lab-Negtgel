package com.architecture.capstone.domain.shipment;

/** Barcode scan recorded by a courier or hub sorter. */
public enum ScanType {
    PICKED_UP,
    HUB_ARRIVAL,
    HUB_DEPARTURE,
    OUT_FOR_DELIVERY,
    DELIVERY_FAILED,
    DELIVERED
}
