package com.architecture.capstone.infrastructure.messaging;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Bounded in-memory audit log (last 1 000 entries). Stand-in for an append-only audit store / SIEM sink;
 * it lets tests and the live demo observe the asynchronous side-channel.
 */
@Component
public class AuditTrail {

    public record Entry(UUID eventId, String eventType, String trackingNumber, String thread, Instant occurredAt) {
    }

    private static final int CAPACITY = 1_000;
    private final List<Entry> entries = new ArrayList<>();

    public synchronized void append(Entry entry) {
        if (entries.size() == CAPACITY) {
            entries.remove(0);
        }
        entries.add(entry);
    }

    public synchronized List<Entry> entries() {
        return List.copyOf(entries);
    }
}
