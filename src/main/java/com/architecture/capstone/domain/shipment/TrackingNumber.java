package com.architecture.capstone.domain.shipment;

import java.util.Objects;
import java.util.random.RandomGenerator;
import java.util.regex.Pattern;

/**
 * Public, customer-facing shipment reference, e.g. {@code SLP7K3M9Q2X4B}.
 *
 * <p>"SLP" prefix + 10 characters from a 32-symbol alphabet without the ambiguous I/O/0/1.
 * 32^10 (~1.1e15) combinations make tracking numbers impractical to enumerate (STRIDE: Information Disclosure).
 */
public record TrackingNumber(String value) {

    private static final String PREFIX = "SLP";
    private static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final int RANDOM_LENGTH = 10;
    private static final Pattern FORMAT = Pattern.compile("^SLP[2-9A-HJ-NP-Z]{10}$");

    public TrackingNumber {
        Objects.requireNonNull(value, "tracking number is required");
        value = value.trim().toUpperCase();
        if (!FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Malformed tracking number: " + value);
        }
    }

    public static TrackingNumber generate(RandomGenerator random) {
        StringBuilder sb = new StringBuilder(PREFIX);
        for (int i = 0; i < RANDOM_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return new TrackingNumber(sb.toString());
    }

    @Override
    public String toString() {
        return value;
    }
}
