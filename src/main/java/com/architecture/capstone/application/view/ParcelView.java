package com.architecture.capstone.application.view;

import java.math.BigDecimal;
import java.util.UUID;

public record ParcelView(UUID parcelId, BigDecimal actualWeightKg, BigDecimal chargeableWeightKg,
                         int lengthCm, int widthCm, int heightCm, String description) {
}
