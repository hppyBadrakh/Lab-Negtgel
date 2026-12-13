package com.architecture.capstone.domain.pricing;

import com.architecture.capstone.domain.shared.Money;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;

/** Next-day air tariff: higher base fee and per-kg charge, plus a per-parcel priority handling fee. */
public final class ExpressRateStrategy implements PricingStrategy {

    private static final BigDecimal BASE_FEE = new BigDecimal("12000");
    private static final BigDecimal PER_KG = new BigDecimal("2500");
    private static final BigDecimal PER_PARCEL_HANDLING = new BigDecimal("1500");
    private final Currency currency;

    public ExpressRateStrategy(Currency currency) {
        this.currency = currency;
    }

    @Override
    public RateQuote quote(PricingContext ctx) {
        return new RateQuote(ctx.serviceLevel(), ctx.chargeableWeight(), List.of(
                new PriceLine("BASE", "Express base fee", new Money(BASE_FEE, currency)),
                new PriceLine("WEIGHT", "Express " + PER_KG + "/kg x " + ctx.chargeableWeight(),
                        new Money(PER_KG.multiply(ctx.chargeableWeight().kilograms()), currency)),
                new PriceLine("HANDLING", "Priority handling x " + ctx.parcelCount() + " parcel(s)",
                        new Money(PER_PARCEL_HANDLING.multiply(BigDecimal.valueOf(ctx.parcelCount())), currency))));
    }
}
