package com.unnatxlabs.ytd4j.application.port.in;

import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.AppTheme;

/**
 * Inbound use case for reading and updating persistent application settings.
 */
public interface ManageSettingsUseCase {

    AppSettings getSettings();

    AppSettings updateSettings(AppSettings updated);

    AppSettings updateTheme(AppTheme theme);
}
