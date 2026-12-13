package com.architecture.capstone.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.architecture.capstone.domain.shared.Money;
import com.architecture.capstone.domain.shipment.Address;
import com.architecture.capstone.domain.shipment.CarrierBooking;
import com.architecture.capstone.domain.shipment.CarrierBookingStatus;
import com.architecture.capstone.domain.shipment.Dimensions;
import com.architecture.capstone.domain.shipment.Parcel;
import com.architecture.capstone.domain.shipment.TrackingNumber;
import com.architecture.capstone.domain.shipment.Weight;
import java.math.BigDecimal;
import java.security.SecureRandom;
import org.junit.jupiter.api.Test;

class ValueObjectTest {

    @Test
    void money_is_normalised_to_two_decimals_and_rejects_negative_amounts() {
        assertThat(Money.of("10.005", "MNT").amount()).isEqualByComparingTo("10.00"); // HALF_EVEN
        assertThat(Money.of("10.015", "MNT").amount()).isEqualByComparingTo("10.02");
        assertThatThrownBy(() -> Money.of("-1", "MNT")).isInstanceOf(IllegalArgumentException.class);
        assertThat(Money.of("5", "MNT")).isEqualTo(Money.of("5.00", "MNT"));
    }

    @Test
    void money_arithmetic_refuses_mixed_currencies() {
        assertThat(Money.of("100", "MNT").percentage(new BigDecimal("12.5")).amount()).isEqualByComparingTo("12.50");
        assertThatThrownBy(() -> Money.of("1", "MNT").plus(Money.of("1", "USD")))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Currency mismatch");
    }

    @Test
    void weight_rejects_negative_values_and_has_gram_precision() {
        assertThat(Weight.ofKilograms("1.23456").kilograms()).isEqualByComparingTo("1.235");
        assertThat(Weight.ofKilograms("2.5").toGrams()).isEqualTo(2500);
        assertThatThrownBy(() -> Weight.ofKilograms("-0.1")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dimensions_compute_volumetric_weight_with_divisor_5000() {
        assertThat(new Dimensions(40, 30, 20).volumetricWeight()).isEqualTo(Weight.ofKilograms("4.8"));
        assertThatThrownBy(() -> new Dimensions(0, 10, 10)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Dimensions(401, 10, 10)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void parcel_is_charged_on_the_greater_of_actual_and_volumetric_weight() {
        Parcel bulky = Parcel.of(Weight.ofKilograms("1"), new Dimensions(50, 50, 40), "Pillows"); // 20 kg volumetric
        Parcel dense = Parcel.of(Weight.ofKilograms("12"), new Dimensions(20, 20, 20), "Tools");   // 1.6 kg volumetric
        assertThat(bulky.chargeableWeight()).isEqualTo(Weight.ofKilograms("20"));
        assertThat(dense.chargeableWeight()).isEqualTo(Weight.ofKilograms("12"));
        assertThatThrownBy(() -> Parcel.of(Weight.ZERO, new Dimensions(1, 1, 1), "")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void address_validates_iso_country_code_and_trims_input() {
        Address a = new Address("  Peace Avenue 17 ", "Ulaanbaatar", "14200", "mn");
        assertThat(a.street()).isEqualTo("Peace Avenue 17");
        assertThat(a.countryCode()).isEqualTo("MN");
        assertThatThrownBy(() -> new Address("x", "y", "14200", "MNG")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Address(" ", "y", "14200", "MN")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void tracking_numbers_are_well_formed_and_unambiguous() {
        SecureRandom random = new SecureRandom();
        for (int i = 0; i < 500; i++) {
            String value = TrackingNumber.generate(random).value();
            assertThat(value).matches("^SLP[2-9A-HJ-NP-Z]{10}$").doesNotContain("O", "I", "0", "1");
        }
        assertThat(new TrackingNumber(" slp23456789ab ").value()).isEqualTo("SLP23456789AB");
        assertThatThrownBy(() -> new TrackingNumber("SLP123")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void confirmed_carrier_booking_requires_a_reference() {
        assertThat(CarrierBooking.pending("down").status()).isEqualTo(CarrierBookingStatus.PENDING_CONFIRMATION);
        assertThatThrownBy(() -> new CarrierBooking("MNX", " ", CarrierBookingStatus.CONFIRMED, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
