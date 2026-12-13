package com.architecture.capstone.application.view;

import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.ShipmentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Full shipment representation for the authenticated shipper / operations staff. */
public record ShipmentView(UUID shipmentId, String trackingNumber, ShipmentStatus status, ServiceLevel serviceLevel,
                           AddressView sender, AddressView recipient, List<ParcelView> parcels,
                           BigDecimal totalChargeableWeightKg, MoneyView bookedPrice, CarrierBookingView carrierBooking,
                           int failedDeliveryAttempts, String cancellationReason,
                           List<TrackingEventView> trackingHistory, Instant createdAt) {
}
