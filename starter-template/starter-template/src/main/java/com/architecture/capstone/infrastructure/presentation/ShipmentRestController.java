package com.architecture.capstone.infrastructure.presentation;

import com.architecture.capstone.application.port.in.ManageShipmentUseCase;
import com.architecture.capstone.application.view.ShipmentView;
import com.architecture.capstone.infrastructure.presentation.dto.CancelShipmentRequest;
import com.architecture.capstone.infrastructure.presentation.dto.CreateShipmentRequest;
import com.architecture.capstone.infrastructure.presentation.dto.ParcelRequest;
import com.architecture.capstone.infrastructure.presentation.dto.RecordScanRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Primary (driving) adapter: translates HTTP into use-case calls. Contains no business logic. */
@RestController
@RequestMapping("/api/v1/shipments")
@Tag(name = "Shipments")
@SecurityRequirement(name = "basicAuth")
@ApiResponse(responseCode = "401", description = "Not authenticated")
@ApiResponse(responseCode = "403", description = "Authenticated but role not permitted")
public class ShipmentRestController {

    private final ManageShipmentUseCase shipments;

    public ShipmentRestController(ManageShipmentUseCase shipments) {
        this.shipments = shipments;
    }

    @PostMapping
    @Operation(summary = "Create a draft shipment (optionally with initial parcels)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Draft created",
                    headers = @Header(name = "Location", description = "URI of the new shipment")),
            @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Business rule violated (e.g. parcel too heavy)", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public ResponseEntity<ShipmentView> create(@Valid @RequestBody CreateShipmentRequest request) {
        ShipmentView created = shipments.createShipment(request.toCommand());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(created.shipmentId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{shipmentId}")
    @Operation(summary = "Get the full shipment")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Found"),
            @ApiResponse(responseCode = "404", description = "Unknown shipment", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public ShipmentView get(@PathVariable UUID shipmentId) {
        return shipments.getShipment(shipmentId);
    }

    @PostMapping("/{shipmentId}/parcels")
    @Operation(summary = "Add a parcel to a draft shipment")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Parcel added",
                    headers = @Header(name = "Location", description = "URI of the shipment")),
            @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Unknown shipment", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Shipment no longer a draft, parcel limit or weight limit reached", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public ResponseEntity<ShipmentView> addParcel(@PathVariable UUID shipmentId, @Valid @RequestBody ParcelRequest request) {
        ShipmentView updated = shipments.addParcel(shipmentId, request.toData());
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/shipments/{id}").buildAndExpand(shipmentId).toUri();
        return ResponseEntity.created(location).body(updated);
    }

    @DeleteMapping("/{shipmentId}/parcels/{parcelId}")
    @Operation(summary = "Remove a parcel from a draft shipment")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Parcel removed"),
            @ApiResponse(responseCode = "404", description = "Unknown shipment or parcel", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Shipment is no longer a draft", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public ResponseEntity<Void> removeParcel(@PathVariable UUID shipmentId, @PathVariable UUID parcelId) {
        shipments.removeParcel(shipmentId, parcelId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{shipmentId}/booking")
    @Operation(summary = "Book the shipment: price it and request a carrier pickup",
            description = "If the carrier is unavailable the booking still succeeds with carrierBooking.status = PENDING_CONFIRMATION (circuit-breaker fallback).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Booked"),
            @ApiResponse(responseCode = "404", description = "Unknown shipment", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Not a draft, no parcels, or below minimum chargeable weight", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public ShipmentView book(@PathVariable UUID shipmentId) {
        return shipments.bookShipment(shipmentId);
    }

    @PostMapping("/{shipmentId}/tracking-events")
    @Operation(summary = "Record a courier / hub scan")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Scan recorded"),
            @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Unknown shipment", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Scan not allowed in current status or out of order", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public ShipmentView recordScan(@PathVariable UUID shipmentId, @Valid @RequestBody RecordScanRequest request) {
        return shipments.recordScan(shipmentId, request.toCommand());
    }

    @PostMapping("/{shipmentId}/cancellation")
    @Operation(summary = "Cancel a shipment that has not been picked up yet")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cancelled"),
            @ApiResponse(responseCode = "400", description = "Reason missing", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Unknown shipment", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Already picked up / terminal", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public ShipmentView cancel(@PathVariable UUID shipmentId, @Valid @RequestBody CancelShipmentRequest request) {
        return shipments.cancelShipment(shipmentId, request.reason());
    }
}
