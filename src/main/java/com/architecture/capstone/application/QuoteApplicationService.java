package com.architecture.capstone.application;

import com.architecture.capstone.application.command.QuoteCommand;
import com.architecture.capstone.application.port.in.QuoteRateUseCase;
import com.architecture.capstone.application.view.RateQuoteView;
import com.architecture.capstone.domain.pricing.PricingContext;
import com.architecture.capstone.domain.pricing.PricingStrategyFactory;
import com.architecture.capstone.domain.shipment.Parcel;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.Weight;
import com.architecture.capstone.domain.shared.BusinessRuleViolationException;
import java.util.List;
import java.util.Objects;

/** Prices a prospective shipment with exactly the same Strategy/Decorator pipeline used at booking time. */
public final class QuoteApplicationService implements QuoteRateUseCase {

    private final PricingStrategyFactory pricingStrategies;

    public QuoteApplicationService(PricingStrategyFactory pricingStrategies) {
        this.pricingStrategies = Objects.requireNonNull(pricingStrategies);
    }

    @Override
    public RateQuoteView quote(QuoteCommand command) {
        ServiceLevel level = Objects.requireNonNull(command.serviceLevel(), "serviceLevel is required");
        List<Parcel> parcels = command.parcels().stream().map(ShipmentMapper::toParcel).toList();
        for (Parcel parcel : parcels) {
            if (!level.accepts(parcel)) {
                throw new BusinessRuleViolationException(level + " accepts at most " + level.maxParcelWeight() + " per parcel");
            }
        }
        Weight chargeable = parcels.stream().map(Parcel::chargeableWeight).reduce(Weight.ZERO, Weight::plus);
        PricingContext context = new PricingContext(level, chargeable, parcels.size(),
                command.originCountry().toUpperCase(), command.destinationCountry().toUpperCase());
        return ShipmentMapper.toView(pricingStrategies.forServiceLevel(level).quote(context));
    }
}
