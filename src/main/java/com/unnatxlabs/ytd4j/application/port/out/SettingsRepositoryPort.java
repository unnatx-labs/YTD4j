package com.unnatxlabs.ytd4j.application.port.out;

import com.unnatxlabs.ytd4j.domain.model.AppSettings;

/**
 * Outbound persistence port for reading and writing user settings.
 */
public interface SettingsRepositoryPort {

    AppSettings load();

    void save(AppSettings settings);
}
