package com.architecture.capstone.domain.pricing;

import com.architecture.capstone.domain.shared.Money;
import java.util.Objects;

/** One itemised charge on a quote (base fee, weight charge, a surcharge...). */
public record PriceLine(String code, String description, Money amount) {
    public PriceLine {
        Objects.requireNonNull(code, "code is required");
        Objects.requireNonNull(description, "description is required");
        Objects.requireNonNull(amount, "amount is required");
    }
}
