package com.architecture.capstone.application.view;

import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.ShipmentStatus;
import java.util.List;

/**
 * Anonymous tracking page projection. Deliberately omits street, postal code, parcel contents and prices
 * (STRIDE: Information Disclosure - anyone holding a tracking number can call this endpoint).
 */
public record PublicTrackingView(String trackingNumber, ShipmentStatus status, ServiceLevel serviceLevel,
                                 String destinationCity, String destinationCountry,
                                 List<TrackingEventView> events) {
}
