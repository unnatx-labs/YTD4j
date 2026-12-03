package com.unnatxlabs.ytd4j.domain.event;

import java.time.Instant;

/**
 * Base contract for all domain events published through the application event bus.
 */
public interface DomainEvent {

    Instant occurredAt();
}
