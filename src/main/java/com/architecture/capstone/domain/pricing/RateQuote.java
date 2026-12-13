package com.architecture.capstone.domain.pricing;

import com.architecture.capstone.domain.shared.Money;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.Weight;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Immutable, itemised price for a given service level and chargeable weight. */
public record RateQuote(ServiceLevel serviceLevel, Weight chargeableWeight, List<PriceLine> lines) {

    public RateQuote {
        Objects.requireNonNull(serviceLevel, "serviceLevel is required");
        Objects.requireNonNull(chargeableWeight, "chargeableWeight is required");
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("A quote needs at least one price line");
        }
        lines = List.copyOf(lines);
        long currencies = lines.stream().map(l -> l.amount().currency()).distinct().count();
        if (currencies != 1) {
            throw new IllegalArgumentException("All price lines of a quote must share one currency");
        }
    }

    public Money total() {
        return lines.stream().map(PriceLine::amount).reduce(Money::plus).orElseThrow();
    }

    public RateQuote withLine(PriceLine line) {
        List<PriceLine> extended = new ArrayList<>(lines);
        extended.add(line);
        return new RateQuote(serviceLevel, chargeableWeight, extended);
    }
}
