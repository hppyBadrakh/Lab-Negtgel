package com.architecture.capstone.infrastructure.presentation;

import com.architecture.capstone.application.port.in.TrackShipmentUseCase;
import com.architecture.capstone.application.view.PublicTrackingView;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Anonymous endpoint - the most exposed surface of the system. Protected by a Resilience4j RateLimiter
 * (STRIDE: Denial of Service, tracking-number enumeration) and returns a PII-minimised projection.
 */
@RestController
@RequestMapping("/api/v1/tracking")
@Tag(name = "Public Tracking")
public class PublicTrackingController {

    private final TrackShipmentUseCase tracking;

    public PublicTrackingController(TrackShipmentUseCase tracking) {
        this.tracking = tracking;
    }

    @GetMapping("/{trackingNumber}")
    @RateLimiter(name = "publicTracking")
    @Operation(summary = "Track a shipment by its public tracking number")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tracking status and checkpoint history"),
            @ApiResponse(responseCode = "404", description = "Unknown or malformed tracking number", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "429", description = "Rate limit exceeded", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public PublicTrackingView track(@PathVariable String trackingNumber) {
        return tracking.track(trackingNumber);
    }
}
