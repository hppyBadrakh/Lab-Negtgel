package com.architecture.capstone.infrastructure.presentation.dto;

import com.architecture.capstone.application.command.ParcelData;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ParcelRequest(
        @Schema(example = "4.2") @NotNull @DecimalMin(value = "0.001") @DecimalMax("1000") BigDecimal weightKg,
        @Schema(example = "40") @NotNull @Min(1) @Max(400) Integer lengthCm,
        @Schema(example = "30") @NotNull @Min(1) @Max(400) Integer widthCm,
        @Schema(example = "20") @NotNull @Min(1) @Max(400) Integer heightCm,
        @Schema(example = "Books") @Size(max = 200) String description) {

    public ParcelData toData() {
        return new ParcelData(weightKg, lengthCm, widthCm, heightCm, description);
    }
}
