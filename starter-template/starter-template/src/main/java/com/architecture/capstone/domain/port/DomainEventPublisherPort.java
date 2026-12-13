package com.architecture.capstone.domain.port;

import com.architecture.capstone.domain.shared.DomainEvent;
import java.util.List;

/** Outbound port: hands domain events to the asynchronous side-channel (notifications, audit, analytics). */
public interface DomainEventPublisherPort {
    void publish(List<? extends DomainEvent> events);
}
