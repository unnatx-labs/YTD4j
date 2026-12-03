package com.unnatxlabs.ytd4j.infrastructure.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.unnatxlabs.ytd4j.application.port.in.GetAppMetadataUseCase;
import com.unnatxlabs.ytd4j.application.port.out.AppMetadataPort;
import com.unnatxlabs.ytd4j.application.service.AppMetadataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

/**
 * Root Spring configuration wiring pure application services to infrastructure adapters and UI components.
 */
@Configuration
@ComponentScan(basePackages = {
        "com.unnatxlabs.ytd4j.infrastructure",
        "com.unnatxlabs.ytd4j.ui"
})
public class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    @Bean
    public OsPlatform osPlatform() {
        return OsPlatform.detect();
    }

    @Bean
    public AppPaths appPaths() {
        AppPaths paths = AppPaths.detect();
        try {
            paths.ensureDirectoriesExist();
        } catch (IOException ex) {
            log.warn("Unable to pre-create application directories under {}", paths.dataDir(), ex);
        }
        return paths;
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(SerializationFeature.INDENT_OUTPUT)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    @Bean
    public GetAppMetadataUseCase getAppMetadataUseCase(AppMetadataPort metadataPort) {
        return new AppMetadataService(metadataPort);
    }
}
