package com.architecture.capstone.domain.pricing;

/**
 * GoF <b>Strategy</b> (behavioural): one interchangeable tariff algorithm per service level.
 * The Shipment aggregate never knows which tariff produced its price - it only validates the resulting quote.
 */
public interface PricingStrategy {
    RateQuote quote(PricingContext context);
}
