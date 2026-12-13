package com.architecture.capstone.infrastructure.messaging;

import com.architecture.capstone.domain.port.DomainEventPublisherPort;
import com.architecture.capstone.domain.shared.DomainEvent;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Secondary adapter: publishes domain events on Spring's in-process event multicaster. Listeners are
 * {@code @Async}, so the HTTP request thread never waits for notifications or audit writes.
 * Swappable for a Kafka/RabbitMQ adapter without touching the domain (see ADR-0001).
 */
@Component
public class SpringDomainEventPublisherAdapter implements DomainEventPublisherPort {

    private final ApplicationEventPublisher publisher;

    public SpringDomainEventPublisherAdapter(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publish(List<? extends DomainEvent> events) {
        events.forEach(publisher::publishEvent);
    }
}
