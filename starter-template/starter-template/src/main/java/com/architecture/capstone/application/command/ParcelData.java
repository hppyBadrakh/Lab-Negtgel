package com.architecture.capstone.application.command;

import java.math.BigDecimal;

public record ParcelData(BigDecimal weightKg, int lengthCm, int widthCm, int heightCm, String description) {
}
