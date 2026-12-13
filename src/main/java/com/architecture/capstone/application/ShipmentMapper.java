package com.architecture.capstone.application;

import com.architecture.capstone.application.command.AddressData;
import com.architecture.capstone.application.command.ParcelData;
import com.architecture.capstone.application.view.AddressView;
import com.architecture.capstone.application.view.CarrierBookingView;
import com.architecture.capstone.application.view.MoneyView;
import com.architecture.capstone.application.view.ParcelView;
import com.architecture.capstone.application.view.PriceLineView;
import com.architecture.capstone.application.view.PublicTrackingView;
import com.architecture.capstone.application.view.RateQuoteView;
import com.architecture.capstone.application.view.ShipmentView;
import com.architecture.capstone.application.view.TrackingEventView;
import com.architecture.capstone.domain.pricing.RateQuote;
import com.architecture.capstone.domain.shared.Money;
import com.architecture.capstone.domain.shipment.Address;
import com.architecture.capstone.domain.shipment.Dimensions;
import com.architecture.capstone.domain.shipment.Parcel;
import com.architecture.capstone.domain.shipment.Shipment;
import com.architecture.capstone.domain.shipment.TrackingEvent;
import com.architecture.capstone.domain.shipment.Weight;
import java.util.List;
import java.util.Objects;

/** DTO mapper between application commands/views and domain value objects. Stateless. */
public final class ShipmentMapper {

    private ShipmentMapper() {
    }

    public static Address toAddress(AddressData data) {
        Objects.requireNonNull(data, "address is required");
        return new Address(data.street(), data.city(), data.postalCode(), data.countryCode());
    }

    public static Parcel toParcel(ParcelData data) {
        Objects.requireNonNull(data, "parcel is required");
        if (data.weightKg() == null) {
            throw new IllegalArgumentException("parcel weightKg is required");
        }
        return Parcel.of(Weight.ofKilograms(data.weightKg()),
                new Dimensions(data.lengthCm(), data.widthCm(), data.heightCm()), data.description());
    }

    public static ShipmentView toView(Shipment s) {
        return new ShipmentView(s.id().value(), s.trackingNumber().value(), s.status(), s.serviceLevel(),
                toView(s.sender()), toView(s.recipient()),
                s.parcels().stream().map(ShipmentMapper::toView).toList(),
                s.totalChargeableWeight().kilograms(),
                s.bookedPrice().map(ShipmentMapper::toView).orElse(null),
                s.carrierBooking().map(c -> new CarrierBookingView(c.status(), c.carrierCode(), c.carrierReference(), c.message())).orElse(null),
                s.failedDeliveryAttempts(),
                s.cancellationReason().orElse(null),
                toEventViews(s.trackingHistory()),
                s.createdAt());
    }

    public static PublicTrackingView toPublicView(Shipment s) {
        return new PublicTrackingView(s.trackingNumber().value(), s.status(), s.serviceLevel(),
                s.recipient().city(), s.recipient().countryCode(), toEventViews(s.trackingHistory()));
    }

    public static RateQuoteView toView(RateQuote quote) {
        Money total = quote.total();
        return new RateQuoteView(quote.serviceLevel(), quote.chargeableWeight().kilograms(),
                quote.lines().stream().map(l -> new PriceLineView(l.code(), l.description(), l.amount().amount())).toList(),
                total.amount(), total.currency().getCurrencyCode());
    }

    private static AddressView toView(Address a) {
        return new AddressView(a.street(), a.city(), a.postalCode(), a.countryCode());
    }

    private static ParcelView toView(Parcel p) {
        return new ParcelView(p.id().value(), p.actualWeight().kilograms(), p.chargeableWeight().kilograms(),
                p.dimensions().lengthCm(), p.dimensions().widthCm(), p.dimensions().heightCm(), p.description());
    }

    private static MoneyView toView(Money m) {
        return new MoneyView(m.amount(), m.currency().getCurrencyCode());
    }

    private static List<TrackingEventView> toEventViews(List<TrackingEvent> events) {
        return events.stream().map(e -> new TrackingEventView(e.scanType(), e.location(), e.occurredAt())).toList();
    }
}
