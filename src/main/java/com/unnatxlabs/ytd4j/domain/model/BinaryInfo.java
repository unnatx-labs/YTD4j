package com.unnatxlabs.ytd4j.domain.model;

import java.nio.file.Path;
import java.util.Objects;

/**
 * Resolved availability, source, location, and version of an external CLI binary.
 */
public record BinaryInfo(
        BinaryTool tool,
        BinarySource source,
        Path executablePath,
        String version
) {
    public BinaryInfo {
        Objects.requireNonNull(tool, "tool must not be null");
        Objects.requireNonNull(source, "source must not be null");
        version = (version == null) ? "" : version.trim();
    }

    public static BinaryInfo missing(BinaryTool tool) {
        return new BinaryInfo(tool, BinarySource.MISSING, null, "");
    }

    public boolean isAvailable() {
        return source != BinarySource.MISSING && executablePath != null;
    }
}
