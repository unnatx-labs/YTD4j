package com.unnatxlabs.ytd4j.ui.edt;

import com.unnatxlabs.ytd4j.domain.event.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.swing.SwingUtilities;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Marshals domain events from background threads safely onto the Swing Event Dispatch Thread (EDT).
 */
@Component
public final class SwingEdtEventBridge {

    private static final Logger log = LoggerFactory.getLogger(SwingEdtEventBridge.class);

    private final Map<Class<? extends DomainEvent>, List<Consumer<? extends DomainEvent>>> listeners =
            new ConcurrentHashMap<>();

    public <T extends DomainEvent> AutoCloseable subscribe(Class<T> eventType, Consumer<T> listener) {
        Objects.requireNonNull(eventType, "eventType must not be null");
        Objects.requireNonNull(listener, "listener must not be null");

        List<Consumer<? extends DomainEvent>> list =
                listeners.computeIfAbsent(eventType, ignored -> new CopyOnWriteArrayList<>());
        list.add(listener);

        return () -> list.remove(listener);
    }

    @EventListener
    public void onDomainEvent(DomainEvent event) {
        if (event == null) {
            return;
        }
        dispatch(event);
    }

    public void dispatch(DomainEvent event) {
        Objects.requireNonNull(event, "event must not be null");
        Runnable delivery = () -> deliverOnEdt(event);
        if (SwingUtilities.isEventDispatchThread()) {
            delivery.run();
        } else {
            SwingUtilities.invokeLater(delivery);
        }
    }

    @SuppressWarnings("unchecked")
    private <T extends DomainEvent> void deliverOnEdt(T event) {
        List<Consumer<? extends DomainEvent>> exactListeners = listeners.get(event.getClass());
        if (exactListeners != null) {
            for (Consumer<? extends DomainEvent> rawListener : exactListeners) {
                try {
                    ((Consumer<T>) rawListener).accept(event);
                } catch (RuntimeException ex) {
                    log.error("Unhandled UI listener exception for event {}", event.getClass().getSimpleName(), ex);
                }
            }
        }

        List<Consumer<? extends DomainEvent>> wildcardListeners = listeners.get(DomainEvent.class);
        if (wildcardListeners != null) {
            for (Consumer<? extends DomainEvent> rawListener : wildcardListeners) {
                try {
                    ((Consumer<DomainEvent>) rawListener).accept(event);
                } catch (RuntimeException ex) {
                    log.error("Unhandled wildcard UI listener exception for event {}", event.getClass().getSimpleName(), ex);
                }
            }
        }
    }
}
