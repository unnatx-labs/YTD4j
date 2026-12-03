package com.unnatxlabs.ytd4j.domain.model;

/**
 * Supported application UI themes.
 */
public enum AppTheme {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    private final String displayName;

    AppTheme(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
