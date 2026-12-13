package com.architecture.capstone.application.view;

import com.architecture.capstone.domain.shipment.ServiceLevel;
import java.math.BigDecimal;
import java.util.List;

public record RateQuoteView(ServiceLevel serviceLevel, BigDecimal chargeableWeightKg, List<PriceLineView> lines,
                            BigDecimal total, String currency) {
}
