package com.architecture.capstone.application.view;

import com.architecture.capstone.domain.shipment.ScanType;
import java.time.Instant;

public record TrackingEventView(ScanType scanType, String location, Instant occurredAt) {
}
