package com.architecture.capstone.application.command;

import com.architecture.capstone.domain.shipment.ScanType;
import java.time.Instant;

/** {@code occurredAt} may be null: the server clock is then used. */
public record RecordScanCommand(ScanType scanType, String location, Instant occurredAt) {
}
