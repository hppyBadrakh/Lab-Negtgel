package com.architecture.capstone.domain;

import static com.architecture.capstone.domain.ShipmentFixtures.MNT;
import static com.architecture.capstone.domain.ShipmentFixtures.pricing;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.architecture.capstone.domain.pricing.CrossBorderSurchargeDecorator;
import com.architecture.capstone.domain.pricing.FuelSurchargeDecorator;
import com.architecture.capstone.domain.pricing.PriceLine;
import com.architecture.capstone.domain.pricing.PricingContext;
import com.architecture.capstone.domain.pricing.PricingStrategy;
import com.architecture.capstone.domain.pricing.RateQuote;
import com.architecture.capstone.domain.pricing.StandardRateStrategy;
import com.architecture.capstone.domain.shared.Money;
import com.architecture.capstone.domain.shipment.ServiceLevel;
import com.architecture.capstone.domain.shipment.Weight;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Strategy (tariffs), Decorator (surcharges) and Factory (assembly) - verified with hand-computed numbers. */
class PricingStrategyTest {

    private static PricingContext ctx(ServiceLevel level, String kg, int parcels, String from, String to) {
        return new PricingContext(level, Weight.ofKilograms(kg), parcels, from, to);
    }

    @Test
    void standard_tariff_is_base_plus_per_kg() {
        RateQuote q = new StandardRateStrategy(MNT).quote(ctx(ServiceLevel.STANDARD, "4.8", 1, "MN", "MN"));
        // 5 000 + 1 200 * 4.8 = 10 760
        assertThat(q.total().amount()).isEqualByComparingTo("10760");
        assertThat(q.lines()).extracting(PriceLine::code).containsExactly("BASE", "WEIGHT");
    }

    @Test
    void factory_wraps_tariff_with_fuel_surcharge_for_domestic_shipments() {
        RateQuote q = pricing().forServiceLevel(ServiceLevel.STANDARD).quote(ctx(ServiceLevel.STANDARD, "4.8", 1, "MN", "MN"));
        // 10 760 + 10 % fuel (1 076) = 11 836, no customs line
        assertThat(q.total().amount()).isEqualByComparingTo("11836");
        assertThat(q.lines()).extracting(PriceLine::code).containsExactly("BASE", "WEIGHT", "FUEL");
    }

    @Test
    void cross_border_fee_is_added_after_fuel_and_is_not_fuel_surcharged() {
        RateQuote q = pricing().forServiceLevel(ServiceLevel.STANDARD).quote(ctx(ServiceLevel.STANDARD, "4.8", 1, "MN", "CN"));
        // 11 836 + 20 000 customs = 31 836
        assertThat(q.total().amount()).isEqualByComparingTo("31836");
        assertThat(q.lines()).extracting(PriceLine::code).containsExactly("BASE", "WEIGHT", "FUEL", "CUSTOMS");
    }

    @Test
    void express_tariff_charges_priority_handling_per_parcel() {
        RateQuote q = pricing().forServiceLevel(ServiceLevel.EXPRESS).quote(ctx(ServiceLevel.EXPRESS, "2", 2, "MN", "MN"));
        // 12 000 + 2 500*2 + 1 500*2 = 20 000 ; +10 % = 22 000
        assertThat(q.total().amount()).isEqualByComparingTo("22000");
    }

    @Test
    void freight_applies_minimum_charge_for_light_consignments() {
        PricingStrategy freight = pricing().forServiceLevel(ServiceLevel.FREIGHT);
        RateQuote light = freight.quote(ctx(ServiceLevel.FREIGHT, "40", 1, "MN", "MN"));   // 36 000 < 60 000 minimum
        RateQuote heavy = freight.quote(ctx(ServiceLevel.FREIGHT, "100", 1, "MN", "MN"));  // 90 000
        assertThat(light.lines().get(0).code()).isEqualTo("MINIMUM");
        assertThat(light.total().amount()).isEqualByComparingTo("66000");
        assertThat(heavy.total().amount()).isEqualByComparingTo("99000");
    }

    @Test
    void decorators_compose_in_any_order_around_any_strategy() {
        PricingStrategy customsThenFuel = new FuelSurchargeDecorator(
                new CrossBorderSurchargeDecorator(new StandardRateStrategy(MNT), Money.of("20000", "MNT")), BigDecimal.TEN);
        RateQuote q = customsThenFuel.quote(ctx(ServiceLevel.STANDARD, "4.8", 1, "MN", "CN"));
        // (10 760 + 20 000) * 1.10 = 33 836 -> order matters, which is why the Factory owns it
        assertThat(q.total().amount()).isEqualByComparingTo("33836");
    }

    @Test
    void zero_fuel_index_adds_no_line_and_invalid_percent_is_rejected() {
        RateQuote q = new FuelSurchargeDecorator(new StandardRateStrategy(MNT), BigDecimal.ZERO)
                .quote(ctx(ServiceLevel.STANDARD, "1", 1, "MN", "MN"));
        assertThat(q.lines()).extracting(PriceLine::code).doesNotContain("FUEL");
        assertThatThrownBy(() -> new FuelSurchargeDecorator(new StandardRateStrategy(MNT), new BigDecimal("101")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
