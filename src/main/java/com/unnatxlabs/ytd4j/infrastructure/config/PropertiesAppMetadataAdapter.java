package com.unnatxlabs.ytd4j.infrastructure.config;

import com.unnatxlabs.ytd4j.application.port.out.AppMetadataPort;
import com.unnatxlabs.ytd4j.domain.model.AppMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Loads build-time application metadata from the filtered ytd4j.properties classpath resource.
 */
@Component
public final class PropertiesAppMetadataAdapter implements AppMetadataPort {

    private static final Logger log = LoggerFactory.getLogger(PropertiesAppMetadataAdapter.class);
    private static final String RESOURCE_PATH = "/ytd4j.properties";

    private final AppMetadata metadata;

    public PropertiesAppMetadataAdapter() {
        this.metadata = loadMetadata();
    }

    @Override
    public AppMetadata getMetadata() {
        return metadata;
    }

    private AppMetadata loadMetadata() {
        Properties props = new Properties();
        try (InputStream in = getClass().getResourceAsStream(RESOURCE_PATH)) {
            if (in != null) {
                props.load(in);
            } else {
                log.warn("Resource {} not found on classpath; using fallback metadata", RESOURCE_PATH);
            }
        } catch (IOException ex) {
            log.warn("Failed to read {}; using fallback metadata", RESOURCE_PATH, ex);
        }

        return new AppMetadata(
                props.getProperty("app.name", "YTD4j"),
                props.getProperty("app.version", "dev"),
                props.getProperty("app.organization", "unnatx-labs"),
                props.getProperty("app.repositoryUrl", "https://github.com/unnatx-labs/YTD4j")
        );
    }
}
