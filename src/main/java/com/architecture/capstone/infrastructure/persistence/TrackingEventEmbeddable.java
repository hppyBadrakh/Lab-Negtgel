package com.architecture.capstone.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.Instant;

@Embeddable
public class TrackingEventEmbeddable {

    @Column(name = "scan_type", nullable = false, length = 32)
    private String scanType;

    @Column(name = "location", nullable = false, length = 120)
    private String location;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected TrackingEventEmbeddable() {
    }

    public TrackingEventEmbeddable(String scanType, String location, Instant occurredAt) {
        this.scanType = scanType;
        this.location = location;
        this.occurredAt = occurredAt;
    }

    public String getScanType() { return scanType; }
    public String getLocation() { return location; }
    public Instant getOccurredAt() { return occurredAt; }
}
