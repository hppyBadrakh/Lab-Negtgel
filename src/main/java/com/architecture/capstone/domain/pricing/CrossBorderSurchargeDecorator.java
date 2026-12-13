package com.architecture.capstone.domain.pricing;

import com.architecture.capstone.domain.shared.Money;
import java.util.Objects;

/** Adds a flat customs-clearance fee when origin and destination countries differ. */
public final class CrossBorderSurchargeDecorator extends PricingStrategyDecorator {

    private final Money customsFee;

    public CrossBorderSurchargeDecorator(PricingStrategy delegate, Money customsFee) {
        super(delegate);
        this.customsFee = Objects.requireNonNull(customsFee, "customs fee is required");
    }

    @Override
    protected RateQuote decorate(RateQuote quote, PricingContext context) {
        if (!context.isCrossBorder()) {
            return quote;
        }
        return quote.withLine(new PriceLine("CUSTOMS",
                "Cross-border clearance " + context.originCountry() + " -> " + context.destinationCountry(), customsFee));
    }
}
