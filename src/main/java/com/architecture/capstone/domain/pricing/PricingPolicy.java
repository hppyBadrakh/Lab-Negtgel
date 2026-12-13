package com.architecture.capstone.domain.pricing;

import com.architecture.capstone.domain.shared.Money;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/** Commercial parameters owned by the business (externalised configuration, injected at startup). */
public record PricingPolicy(Currency currency, BigDecimal fuelSurchargePercent, Money crossBorderFee) {
    public PricingPolicy {
        Objects.requireNonNull(currency, "currency is required");
        Objects.requireNonNull(fuelSurchargePercent, "fuelSurchargePercent is required");
        Objects.requireNonNull(crossBorderFee, "crossBorderFee is required");
        if (!crossBorderFee.currency().equals(currency)) {
            throw new IllegalArgumentException("crossBorderFee must be in the policy currency");
        }
    }
}
