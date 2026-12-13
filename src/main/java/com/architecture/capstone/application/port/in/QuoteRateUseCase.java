package com.architecture.capstone.application.port.in;

import com.architecture.capstone.application.command.QuoteCommand;
import com.architecture.capstone.application.view.RateQuoteView;

/** Inbound port: price a hypothetical shipment without creating it. */
public interface QuoteRateUseCase {
    RateQuoteView quote(QuoteCommand command);
}
