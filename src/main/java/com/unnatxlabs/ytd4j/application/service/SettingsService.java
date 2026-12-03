package com.unnatxlabs.ytd4j.application.service;

import com.unnatxlabs.ytd4j.application.port.in.ManageSettingsUseCase;
import com.unnatxlabs.ytd4j.application.port.out.EventBusPort;
import com.unnatxlabs.ytd4j.application.port.out.SettingsRepositoryPort;
import com.unnatxlabs.ytd4j.domain.event.SettingsUpdatedEvent;
import com.unnatxlabs.ytd4j.domain.event.StatusMessageEvent;
import com.unnatxlabs.ytd4j.domain.event.ThemeChangedEvent;
import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.AppTheme;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Pure Java application service managing user settings and publishing update events.
 */
public final class SettingsService implements ManageSettingsUseCase {

    private static final Logger log = LoggerFactory.getLogger(SettingsService.class);

    private final SettingsRepositoryPort repository;
    private final EventBusPort eventBus;
    private final AtomicReference<AppSettings> currentSettings;

    public SettingsService(SettingsRepositoryPort repository, EventBusPort eventBus) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus must not be null");
        this.currentSettings = new AtomicReference<>(repository.load());
    }

    @Override
    public AppSettings getSettings() {
        return currentSettings.get();
    }

    @Override
    public synchronized AppSettings updateSettings(AppSettings updated) {
        Objects.requireNonNull(updated, "updated settings must not be null");
        AppSettings previous = currentSettings.get();

        repository.save(updated);
        currentSettings.set(updated);

        log.info("Updated application settings");
        eventBus.publish(SettingsUpdatedEvent.of(updated));
        if (previous.theme() != updated.theme()) {
            eventBus.publish(ThemeChangedEvent.of(updated.theme()));
        }
        eventBus.publish(StatusMessageEvent.success("Settings saved"));
        return updated;
    }

    @Override
    public synchronized AppSettings updateTheme(AppTheme theme) {
        Objects.requireNonNull(theme, "theme must not be null");
        AppSettings current = currentSettings.get();
        if (current.theme() == theme) {
            return current;
        }
        AppSettings updated = current.withTheme(theme);
        repository.save(updated);
        currentSettings.set(updated);

        eventBus.publish(SettingsUpdatedEvent.of(updated));
        eventBus.publish(ThemeChangedEvent.of(theme));
        eventBus.publish(StatusMessageEvent.info("Theme switched to " + theme.displayName()));
        return updated;
    }
}
