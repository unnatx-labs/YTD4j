package com.unnatxlabs.ytd4j.domain.model;

import java.util.Objects;

/**
 * Immutable build and project metadata for YTD4j.
 */
public record AppMetadata(
        String name,
        String version,
        String organization,
        String repositoryUrl
) {
    public AppMetadata {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(version, "version must not be null");
        Objects.requireNonNull(organization, "organization must not be null");
        Objects.requireNonNull(repositoryUrl, "repositoryUrl must not be null");
    }
}
