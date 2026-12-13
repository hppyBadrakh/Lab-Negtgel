package com.architecture.capstone.infrastructure.presentation;

import com.architecture.capstone.application.port.in.QuoteRateUseCase;
import com.architecture.capstone.application.view.RateQuoteView;
import com.architecture.capstone.infrastructure.presentation.dto.QuoteRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/quotes")
@Tag(name = "Quotes")
public class QuoteRestController {

    private final QuoteRateUseCase quotes;

    public QuoteRestController(QuoteRateUseCase quotes) {
        this.quotes = quotes;
    }

    @PostMapping
    @Operation(summary = "Get an itemised rate quote (base tariff + fuel + customs surcharges)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Quote calculated (not persisted)"),
            @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Parcel exceeds the service level's weight limit", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public RateQuoteView quote(@Valid @RequestBody QuoteRequest request) {
        return quotes.quote(request.toCommand());
    }
}
