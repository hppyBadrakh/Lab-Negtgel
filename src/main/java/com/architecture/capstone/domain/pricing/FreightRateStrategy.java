package com.architecture.capstone.domain.pricing;

import com.architecture.capstone.domain.shared.Money;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;

/** Palletised freight tariff: low per-kg rate but a minimum charge per consignment. */
public final class FreightRateStrategy implements PricingStrategy {

    private static final BigDecimal PER_KG = new BigDecimal("900");
    private static final BigDecimal MINIMUM_CHARGE = new BigDecimal("60000");
    private final Currency currency;

    public FreightRateStrategy(Currency currency) {
        this.currency = currency;
    }

    @Override
    public RateQuote quote(PricingContext ctx) {
        Money byWeight = new Money(PER_KG.multiply(ctx.chargeableWeight().kilograms()), currency);
        Money minimum = new Money(MINIMUM_CHARGE, currency);
        PriceLine line = minimum.isGreaterThan(byWeight)
                ? new PriceLine("MINIMUM", "Freight minimum charge", minimum)
                : new PriceLine("WEIGHT", "Freight " + PER_KG + "/kg x " + ctx.chargeableWeight(), byWeight);
        return new RateQuote(ctx.serviceLevel(), ctx.chargeableWeight(), List.of(line));
    }
}
