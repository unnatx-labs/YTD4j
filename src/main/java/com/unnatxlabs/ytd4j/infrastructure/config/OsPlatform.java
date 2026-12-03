package com.unnatxlabs.ytd4j.infrastructure.config;

import java.util.Locale;

/**
 * Operating system classification and platform-specific naming helpers.
 */
public enum OsPlatform {
    WINDOWS(".exe"),
    MACOS(""),
    LINUX("");

    private final String executableSuffix;

    OsPlatform(String executableSuffix) {
        this.executableSuffix = executableSuffix;
    }

    public String executableName(String baseName) {
        return baseName + executableSuffix;
    }

    public String executableSuffix() {
        return executableSuffix;
    }

    public boolean isWindows() {
        return this == WINDOWS;
    }

    public boolean isMacOs() {
        return this == MACOS;
    }

    public boolean isLinux() {
        return this == LINUX;
    }

    public static OsPlatform detect() {
        return fromOsName(System.getProperty("os.name", ""));
    }

    public static OsPlatform fromOsName(String osName) {
        if (osName == null) {
            return LINUX;
        }
        String normalized = osName.toLowerCase(Locale.ROOT);
        if (normalized.contains("mac") || normalized.contains("darwin")) {
            return MACOS;
        }
        if (normalized.contains("win")) {
            return WINDOWS;
        }
        return LINUX;
    }

    public static String detectArch() {
        String arch = System.getProperty("os.arch", "amd64").toLowerCase(Locale.ROOT);
        if (arch.contains("aarch64") || arch.contains("arm64")) {
            return "arm64";
        }
        return "amd64";
    }
}
