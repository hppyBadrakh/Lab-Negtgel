package com.architecture.capstone.domain.pricing;

import com.architecture.capstone.domain.shipment.ServiceLevel;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * GoF <b>Factory</b> (creational): the single place that knows how to assemble a fully decorated pricing
 * pipeline for a service level. Callers ask for "the EXPRESS strategy" and never wire decorators themselves.
 *
 * <pre>CrossBorder( Fuel( BaseTariff ) )</pre>
 * Fuel applies to the transport charge only; the customs fee is a pass-through and is not fuel-surcharged.
 */
public final class PricingStrategyFactory {

    private final Map<ServiceLevel, PricingStrategy> strategies = new EnumMap<>(ServiceLevel.class);

    public PricingStrategyFactory(PricingPolicy policy) {
        Objects.requireNonNull(policy, "policy is required");
        for (ServiceLevel level : ServiceLevel.values()) {
            PricingStrategy base = switch (level) {
                case STANDARD -> new StandardRateStrategy(policy.currency());
                case EXPRESS -> new ExpressRateStrategy(policy.currency());
                case FREIGHT -> new FreightRateStrategy(policy.currency());
            };
            PricingStrategy withFuel = new FuelSurchargeDecorator(base, policy.fuelSurchargePercent());
            strategies.put(level, new CrossBorderSurchargeDecorator(withFuel, policy.crossBorderFee()));
        }
    }

    public PricingStrategy forServiceLevel(ServiceLevel serviceLevel) {
        return strategies.get(Objects.requireNonNull(serviceLevel, "serviceLevel is required"));
    }
}
