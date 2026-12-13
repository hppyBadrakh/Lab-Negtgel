package com.architecture.capstone.domain.pricing;

import java.math.BigDecimal;

/** Adds a fuel surcharge as a percentage of everything quoted so far (index updated monthly by Finance). */
public final class FuelSurchargeDecorator extends PricingStrategyDecorator {

    private final BigDecimal percent;

    public FuelSurchargeDecorator(PricingStrategy delegate, BigDecimal percent) {
        super(delegate);
        if (percent == null || percent.signum() < 0 || percent.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("fuel surcharge percent must be within 0..100");
        }
        this.percent = percent;
    }

    @Override
    protected RateQuote decorate(RateQuote quote, PricingContext context) {
        if (percent.signum() == 0) {
            return quote;
        }
        return quote.withLine(new PriceLine("FUEL", "Fuel surcharge " + percent.stripTrailingZeros().toPlainString() + "%",
                quote.total().percentage(percent)));
    }
}
