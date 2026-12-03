package com.unnatxlabs.ytd4j.application.port.in;

import com.unnatxlabs.ytd4j.domain.model.AppMetadata;

/**
 * Inbound use case for querying application build and identity metadata.
 */
public interface GetAppMetadataUseCase {

    AppMetadata getAppMetadata();
}
