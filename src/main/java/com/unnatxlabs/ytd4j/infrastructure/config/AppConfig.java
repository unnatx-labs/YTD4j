package com.unnatxlabs.ytd4j.infrastructure.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.unnatxlabs.ytd4j.application.port.in.DownloadQueueUseCase;
import com.unnatxlabs.ytd4j.application.port.in.GetAppMetadataUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageBinariesUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageHistoryUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageSettingsUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ProbeMediaUseCase;
import com.unnatxlabs.ytd4j.application.port.out.AppMetadataPort;
import com.unnatxlabs.ytd4j.application.port.out.BinaryManagerPort;
import com.unnatxlabs.ytd4j.application.port.out.EventBusPort;
import com.unnatxlabs.ytd4j.application.port.out.HistoryRepositoryPort;
import com.unnatxlabs.ytd4j.application.port.out.MediaEnginePort;
import com.unnatxlabs.ytd4j.application.port.out.SettingsRepositoryPort;
import com.unnatxlabs.ytd4j.application.service.AppMetadataService;
import com.unnatxlabs.ytd4j.application.service.BinarySetupService;
import com.unnatxlabs.ytd4j.application.service.DownloadQueueService;
import com.unnatxlabs.ytd4j.application.service.HistoryService;
import com.unnatxlabs.ytd4j.application.service.MediaProbeService;
import com.unnatxlabs.ytd4j.application.service.SettingsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.concurrent.ExecutorService;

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

    @Bean
    public ManageSettingsUseCase manageSettingsUseCase(
            SettingsRepositoryPort settingsRepository,
            EventBusPort eventBus
    ) {
        return new SettingsService(settingsRepository, eventBus);
    }

    @Bean
    public ManageHistoryUseCase manageHistoryUseCase(
            HistoryRepositoryPort historyRepository,
            EventBusPort eventBus
    ) {
        return new HistoryService(historyRepository, eventBus);
    }

    @Bean
    public ManageBinariesUseCase manageBinariesUseCase(
            BinaryManagerPort binaryManager,
            ManageSettingsUseCase settingsUseCase,
            EventBusPort eventBus,
            @Qualifier("ioExecutor") ExecutorService ioExecutor
    ) {
        return new BinarySetupService(binaryManager, settingsUseCase, eventBus, ioExecutor);
    }

    @Bean
    public ProbeMediaUseCase probeMediaUseCase(
            MediaEnginePort mediaEngine,
            ManageBinariesUseCase binariesUseCase,
            EventBusPort eventBus,
            @Qualifier("ioExecutor") ExecutorService ioExecutor
    ) {
        return new MediaProbeService(mediaEngine, binariesUseCase, eventBus, ioExecutor);
    }

    @Bean(destroyMethod = "cancelAllActive")
    public DownloadQueueUseCase downloadQueueUseCase(
            MediaEnginePort mediaEngine,
            ManageSettingsUseCase settingsUseCase,
            ManageBinariesUseCase binariesUseCase,
            ManageHistoryUseCase historyUseCase,
            EventBusPort eventBus,
            @Qualifier("ioExecutor") ExecutorService ioExecutor
    ) {
        return new DownloadQueueService(mediaEngine, settingsUseCase, binariesUseCase, historyUseCase, eventBus, ioExecutor);
    }
}
