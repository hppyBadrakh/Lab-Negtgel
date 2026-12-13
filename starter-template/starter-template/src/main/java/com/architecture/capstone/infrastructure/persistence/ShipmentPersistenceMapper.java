package com.architecture.capstone.infrastructure.persistence;

import com.architecture.capstone.domain.shared.Money;
import com.architecture.capstone.domain.shipment.Address;
import com.architecture.capstone.domain.shipment.CarrierBooking;
import com.architecture.capstone.domain.shipment.CarrierBookingStatus;
import com.architecture.capstone.domain.shipment.Dimensions;
import com.architecture.capstone.domain.shipment.Parcel;
import com.architecture.capstone.domain.shipment.ParcelId;
import com.architecture.capstone.domain.shipment.ScanType;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.Shipment;
import com.architecture.capstone.domain.shipment.ShipmentId;
import com.architecture.capstone.domain.shipment.ShipmentStatus;
import com.architecture.capstone.domain.shipment.TrackingEvent;
import com.architecture.capstone.domain.shipment.TrackingNumber;
import com.architecture.capstone.domain.shipment.Weight;
import java.util.Currency;
import org.springframework.stereotype.Component;

/** Maps between the domain aggregate snapshot and the relational persistence model. */
@Component
public class ShipmentPersistenceMapper {

    public Shipment toDomain(ShipmentJpaEntity e) {
        Money price = e.getBookedPriceAmount() == null ? null
                : new Money(e.getBookedPriceAmount(), Currency.getInstance(e.getBookedPriceCurrency()));
        CarrierBooking carrier = e.getCarrierStatus() == null ? null
                : new CarrierBooking(e.getCarrierCode(), e.getCarrierReference(),
                CarrierBookingStatus.valueOf(e.getCarrierStatus()), e.getCarrierMessage());
        return Shipment.restore(new Shipment.Snapshot(
                ShipmentId.of(e.getId()),
                new TrackingNumber(e.getTrackingNumber()),
                new Address(e.getSenderStreet(), e.getSenderCity(), e.getSenderPostalCode(), e.getSenderCountry()),
                new Address(e.getRecipientStreet(), e.getRecipientCity(), e.getRecipientPostalCode(), e.getRecipientCountry()),
                ServiceLevel.valueOf(e.getServiceLevel()),
                e.getCreatedAt(),
                ShipmentStatus.valueOf(e.getStatus()),
                e.getParcels().stream().map(p -> new Parcel(ParcelId.of(p.getParcelId()), Weight.ofKilograms(p.getWeightKg()),
                        new Dimensions(p.getLengthCm(), p.getWidthCm(), p.getHeightCm()), p.getDescription())).toList(),
                e.getTrackingEvents().stream().map(t -> new TrackingEvent(ScanType.valueOf(t.getScanType()),
                        t.getLocation(), t.getOccurredAt())).toList(),
                price, carrier, e.getFailedDeliveryAttempts(), e.getCancellationReason(), e.getVersion()));
    }

    /** Copies the aggregate's state onto a (new or managed) entity. The version is managed by JPA itself. */
    public void copyToEntity(Shipment shipment, ShipmentJpaEntity e) {
        Shipment.Snapshot s = shipment.snapshot();
        e.setTrackingNumber(s.trackingNumber().value());
        e.setStatus(s.status().name());
        e.setServiceLevel(s.serviceLevel().name());
        e.setSenderStreet(s.sender().street());
        e.setSenderCity(s.sender().city());
        e.setSenderPostalCode(s.sender().postalCode());
        e.setSenderCountry(s.sender().countryCode());
        e.setRecipientStreet(s.recipient().street());
        e.setRecipientCity(s.recipient().city());
        e.setRecipientPostalCode(s.recipient().postalCode());
        e.setRecipientCountry(s.recipient().countryCode());
        e.setBookedPriceAmount(s.bookedPrice() == null ? null : s.bookedPrice().amount());
        e.setBookedPriceCurrency(s.bookedPrice() == null ? null : s.bookedPrice().currency().getCurrencyCode());
        CarrierBooking c = s.carrierBooking();
        e.setCarrierCode(c == null ? null : c.carrierCode());
        e.setCarrierReference(c == null ? null : c.carrierReference());
        e.setCarrierStatus(c == null ? null : c.status().name());
        e.setCarrierMessage(c == null ? null : c.message());
        e.setFailedDeliveryAttempts(s.failedDeliveryAttempts());
        e.setCancellationReason(s.cancellationReason());
        e.setCreatedAt(s.createdAt());
        e.getParcels().clear();
        s.parcels().forEach(p -> e.getParcels().add(new ParcelEmbeddable(p.id().value(), p.actualWeight().kilograms(),
                p.dimensions().lengthCm(), p.dimensions().widthCm(), p.dimensions().heightCm(), p.description())));
        e.getTrackingEvents().clear();
        s.trackingHistory().forEach(t -> e.getTrackingEvents().add(
                new TrackingEventEmbeddable(t.scanType().name(), t.location(), t.occurredAt())));
    }
}
