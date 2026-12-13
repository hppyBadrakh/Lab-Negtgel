package com.architecture.capstone.infrastructure.presentation.dto;

import com.architecture.capstone.application.command.AddressData;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AddressRequest(
        @Schema(example = "Peace Avenue 17") @NotBlank @Size(max = 120) String street,
        @Schema(example = "Ulaanbaatar") @NotBlank @Size(max = 80) String city,
        @Schema(example = "14200") @NotBlank @Pattern(regexp = "^[A-Za-z0-9 -]{3,10}$") String postalCode,
        @Schema(example = "MN") @NotBlank @Pattern(regexp = "^[A-Z]{2}$", message = "must be an ISO 3166-1 alpha-2 code") String countryCode) {

    public AddressData toData() {
        return new AddressData(street, city, postalCode, countryCode);
    }
}
