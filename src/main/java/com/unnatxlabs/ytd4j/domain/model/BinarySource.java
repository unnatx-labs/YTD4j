package com.unnatxlabs.ytd4j.domain.model;

/**
 * Indicates where a resolved CLI binary was located.
 */
public enum BinarySource {
    CUSTOM("Custom Path"),
    MANAGED("Managed"),
    SYSTEM_PATH("System PATH"),
    MISSING("Not Installed");

    private final String label;

    BinarySource(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
