package com.architecture.capstone.domain.shipment;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Immutable Value Object: outer box dimensions in whole centimetres.
 * Volumetric ("dimensional") weight uses the industry divisor 5000 cm3/kg.
 */
public record Dimensions(int lengthCm, int widthCm, int heightCm) {

    public static final int MAX_SIDE_CM = 400;
    private static final BigDecimal VOLUMETRIC_DIVISOR = BigDecimal.valueOf(5000);

    public Dimensions {
        requireSide("length", lengthCm);
        requireSide("width", widthCm);
        requireSide("height", heightCm);
    }

    private static void requireSide(String name, int value) {
        if (value < 1 || value > MAX_SIDE_CM) {
            throw new IllegalArgumentException(name + " must be between 1 and " + MAX_SIDE_CM + " cm");
        }
    }

    public long volumeCubicCm() {
        return (long) lengthCm * widthCm * heightCm;
    }

    public Weight volumetricWeight() {
        return Weight.ofKilograms(BigDecimal.valueOf(volumeCubicCm()).divide(VOLUMETRIC_DIVISOR, 3, RoundingMode.HALF_UP));
    }
}
