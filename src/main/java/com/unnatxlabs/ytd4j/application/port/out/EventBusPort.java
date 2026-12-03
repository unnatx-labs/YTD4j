package com.unnatxlabs.ytd4j.application.port.out;

import com.unnatxlabs.ytd4j.domain.event.DomainEvent;

/**
 * Outbound port for publishing domain events without coupling core logic to Spring or Swing.
 */
public interface EventBusPort {

    void publish(DomainEvent event);
}
