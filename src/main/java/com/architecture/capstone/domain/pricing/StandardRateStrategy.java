package com.architecture.capstone.domain.pricing;

import com.architecture.capstone.domain.shared.Money;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;

/** Road network tariff: flat base fee + per-kg charge on chargeable weight. */
public final class StandardRateStrategy implements PricingStrategy {

    private static final BigDecimal BASE_FEE = new BigDecimal("5000");
    private static final BigDecimal PER_KG = new BigDecimal("1200");
    private final Currency currency;

    public StandardRateStrategy(Currency currency) {
        this.currency = currency;
    }

    @Override
    public RateQuote quote(PricingContext ctx) {
        return new RateQuote(ctx.serviceLevel(), ctx.chargeableWeight(), List.of(
                new PriceLine("BASE", "Standard base fee", new Money(BASE_FEE, currency)),
                new PriceLine("WEIGHT", "Standard " + PER_KG + "/kg x " + ctx.chargeableWeight(),
                        new Money(PER_KG.multiply(ctx.chargeableWeight().kilograms()), currency))));
    }
}
