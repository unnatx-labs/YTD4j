package com.unnatxlabs.ytd4j.application.port.out;

import com.unnatxlabs.ytd4j.domain.model.AppMetadata;

/**
 * Outbound port providing build and application metadata.
 */
public interface AppMetadataPort {

    AppMetadata getMetadata();
}
