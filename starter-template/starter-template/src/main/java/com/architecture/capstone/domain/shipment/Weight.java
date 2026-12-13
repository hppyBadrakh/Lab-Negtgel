package com.architecture.capstone.domain.shipment;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Immutable Value Object: a mass in kilograms, scale 3 (gram precision), never negative. */
public record Weight(BigDecimal kilograms) implements Comparable<Weight> {

    // Declaration order matters: ZERO's constructor reads UPPER_BOUND_KG during class initialisation.
    private static final BigDecimal UPPER_BOUND_KG = new BigDecimal("100000");
    public static final Weight ZERO = new Weight(BigDecimal.ZERO);

    public Weight {
        if (kilograms == null || kilograms.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Weight must be zero or positive");
        }
        if (kilograms.compareTo(UPPER_BOUND_KG) > 0) {
            throw new IllegalArgumentException("Weight exceeds plausible upper bound of 100 t");
        }
        kilograms = kilograms.setScale(3, RoundingMode.HALF_UP);
    }

    public static Weight ofKilograms(String kg) {
        return new Weight(new BigDecimal(kg));
    }

    public static Weight ofKilograms(BigDecimal kg) {
        return new Weight(kg);
    }

    public Weight plus(Weight other) {
        return new Weight(kilograms.add(other.kilograms));
    }

    public boolean isZero() {
        return kilograms.signum() == 0;
    }

    public boolean isGreaterThan(Weight other) {
        return compareTo(other) > 0;
    }

    public boolean isLessThan(Weight other) {
        return compareTo(other) < 0;
    }

    public Weight max(Weight other) {
        return isGreaterThan(other) ? this : other;
    }

    public long toGrams() {
        return kilograms.movePointRight(3).longValueExact();
    }

    @Override
    public int compareTo(Weight other) {
        return kilograms.compareTo(other.kilograms);
    }

    @Override
    public String toString() {
        return kilograms.toPlainString() + " kg";
    }
}
