package com.architecture.capstone.domain.pricing;

import java.util.Objects;

/**
 * GoF <b>Decorator</b> (structural): wraps any {@link PricingStrategy} and adds an itemised surcharge on top,
 * without touching the base tariffs. Surcharges can be stacked in any order by the factory.
 */
public abstract class PricingStrategyDecorator implements PricingStrategy {

    private final PricingStrategy delegate;

    protected PricingStrategyDecorator(PricingStrategy delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate strategy is required");
    }

    @Override
    public final RateQuote quote(PricingContext context) {
        return decorate(delegate.quote(context), context);
    }

    protected abstract RateQuote decorate(RateQuote undecorated, PricingContext context);
}
