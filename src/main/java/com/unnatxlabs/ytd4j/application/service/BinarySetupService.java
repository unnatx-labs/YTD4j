package com.unnatxlabs.ytd4j.application.service;

import com.unnatxlabs.ytd4j.application.port.in.ManageBinariesUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageSettingsUseCase;
import com.unnatxlabs.ytd4j.application.port.out.BinaryManagerPort;
import com.unnatxlabs.ytd4j.application.port.out.EventBusPort;
import com.unnatxlabs.ytd4j.domain.event.BinariesStatusChangedEvent;
import com.unnatxlabs.ytd4j.domain.event.BinaryDownloadProgressEvent;
import com.unnatxlabs.ytd4j.domain.event.StatusMessageEvent;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.BinaryInfo;
import com.unnatxlabs.ytd4j.domain.model.BinaryTool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Coordinates inspection, installation, and updates for managed yt-dlp and ffmpeg binaries.
 */
public final class BinarySetupService implements ManageBinariesUseCase {

    private static final Logger log = LoggerFactory.getLogger(BinarySetupService.class);

    private final BinaryManagerPort binaryManager;
    private final ManageSettingsUseCase settingsUseCase;
    private final EventBusPort eventBus;
    private final ExecutorService executor;
    private final AtomicReference<BinariesStatus> cachedStatus = new AtomicReference<>(BinariesStatus.unknown());

    public BinarySetupService(
            BinaryManagerPort binaryManager,
            ManageSettingsUseCase settingsUseCase,
            EventBusPort eventBus,
            ExecutorService executor
    ) {
        this.binaryManager = Objects.requireNonNull(binaryManager, "binaryManager must not be null");
        this.settingsUseCase = Objects.requireNonNull(settingsUseCase, "settingsUseCase must not be null");
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus must not be null");
        this.executor = Objects.requireNonNull(executor, "executor must not be null");
    }

    @Override
    public BinariesStatus getCachedStatus() {
        return cachedStatus.get();
    }

    @Override
    public CompletableFuture<BinariesStatus> refreshStatusAsync() {
        return CompletableFuture.supplyAsync(() -> {
            log.debug("Inspecting yt-dlp and ffmpeg binary availability...");
            BinariesStatus status = binaryManager.inspect(settingsUseCase.getSettings());
            updateAndPublishStatus(status);
            return status;
        }, executor);
    }

    @Override
    public CompletableFuture<BinariesStatus> installMissingBinariesAsync() {
        return CompletableFuture.supplyAsync(() -> {
            BinariesStatus current = binaryManager.inspect(settingsUseCase.getSettings());
            if (!current.ytDlp().isAvailable()) {
                installToolSync(BinaryTool.YT_DLP);
            }
            if (!current.ffmpeg().isAvailable()) {
                installToolSync(BinaryTool.FFMPEG);
            }
            BinariesStatus updated = binaryManager.inspect(settingsUseCase.getSettings());
            updateAndPublishStatus(updated);
            if (updated.allReady()) {
                eventBus.publish(StatusMessageEvent.success("yt-dlp and ffmpeg are ready"));
            }
            return updated;
        }, executor);
    }

    @Override
    public CompletableFuture<BinaryInfo> installOrUpdateToolAsync(BinaryTool tool) {
        Objects.requireNonNull(tool, "tool must not be null");
        return CompletableFuture.supplyAsync(() -> {
            BinaryInfo info = installToolSync(tool);
            BinariesStatus refreshed = binaryManager.inspect(settingsUseCase.getSettings());
            updateAndPublishStatus(refreshed);
            eventBus.publish(StatusMessageEvent.success(
                    tool.executableBaseName() + " ready" + (info.version().isBlank() ? "" : " (" + info.version() + ")")
            ));
            return refreshed.forTool(tool);
        }, executor);
    }

    private BinaryInfo installToolSync(BinaryTool tool) {
        eventBus.publish(StatusMessageEvent.info("Installing " + tool.executableBaseName() + "..."));
        return binaryManager.installOrUpdate(
                tool,
                progress -> eventBus.publish(BinaryDownloadProgressEvent.of(progress))
        );
    }

    private void updateAndPublishStatus(BinariesStatus status) {
        cachedStatus.set(status);
        eventBus.publish(BinariesStatusChangedEvent.of(status));
    }
}
