package com.architecture.capstone.domain.shared;

import java.time.Instant;
import java.util.UUID;

/** Marker contract for every fact that happened inside the domain. Events are immutable records. */
public interface DomainEvent {
    UUID eventId();

    Instant occurredAt();
}
