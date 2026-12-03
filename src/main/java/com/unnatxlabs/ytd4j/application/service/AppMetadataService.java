package com.unnatxlabs.ytd4j.application.service;

import com.unnatxlabs.ytd4j.application.port.in.GetAppMetadataUseCase;
import com.unnatxlabs.ytd4j.application.port.out.AppMetadataPort;
import com.unnatxlabs.ytd4j.domain.model.AppMetadata;

import java.util.Objects;

/**
 * Pure Java application service serving build and organization metadata.
 */
public final class AppMetadataService implements GetAppMetadataUseCase {

    private final AppMetadataPort metadataPort;

    public AppMetadataService(AppMetadataPort metadataPort) {
        this.metadataPort = Objects.requireNonNull(metadataPort, "metadataPort must not be null");
    }

    @Override
    public AppMetadata getAppMetadata() {
        return metadataPort.getMetadata();
    }
}
