package com.architecture.capstone.domain.shipment;

import java.util.regex.Pattern;

/** Immutable Value Object: a postal address. Country is an ISO 3166-1 alpha-2 code. */
public record Address(String street, String city, String postalCode, String countryCode) {

    private static final Pattern COUNTRY = Pattern.compile("^[A-Z]{2}$");
    private static final Pattern POSTAL_CODE = Pattern.compile("^[A-Za-z0-9 -]{3,10}$");

    public Address {
        street = requireText("street", street, 120);
        city = requireText("city", city, 80);
        postalCode = requireText("postalCode", postalCode, 10);
        countryCode = requireText("countryCode", countryCode, 2).toUpperCase();
        if (!COUNTRY.matcher(countryCode).matches()) {
            throw new IllegalArgumentException("countryCode must be an ISO 3166-1 alpha-2 code");
        }
        if (!POSTAL_CODE.matcher(postalCode).matches()) {
            throw new IllegalArgumentException("postalCode has an invalid format");
        }
    }

    private static String requireText(String field, String value, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(field + " must be at most " + maxLength + " characters");
        }
        return trimmed;
    }

    public boolean isSameCountryAs(Address other) {
        return countryCode.equals(other.countryCode);
    }
}
