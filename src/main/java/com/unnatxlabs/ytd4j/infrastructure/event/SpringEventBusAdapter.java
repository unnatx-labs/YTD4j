package com.unnatxlabs.ytd4j.infrastructure.event;

import com.unnatxlabs.ytd4j.application.port.out.EventBusPort;
import com.unnatxlabs.ytd4j.domain.event.DomainEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Bridges domain event publishing to Spring's ApplicationEventPublisher.
 */
@Component
public final class SpringEventBusAdapter implements EventBusPort {

    private final ApplicationEventPublisher publisher;

    public SpringEventBusAdapter(ApplicationEventPublisher publisher) {
        this.publisher = Objects.requireNonNull(publisher, "publisher must not be null");
    }

    @Override
    public void publish(DomainEvent event) {
        Objects.requireNonNull(event, "event must not be null");
        publisher.publishEvent(event);
    }
}
