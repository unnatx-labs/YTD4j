package com.unnatxlabs.ytd4j.application.service;

import com.unnatxlabs.ytd4j.application.port.in.ManageBinariesUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ProbeMediaUseCase;
import com.unnatxlabs.ytd4j.application.port.out.EventBusPort;
import com.unnatxlabs.ytd4j.application.port.out.MediaEnginePort;
import com.unnatxlabs.ytd4j.domain.event.StatusMessageEvent;
import com.unnatxlabs.ytd4j.domain.exception.MediaProbeException;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.MediaProbeResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

/**
 * Pure Java application service validating URLs, ensuring yt-dlp readiness, and probing media metadata.
 */
public final class MediaProbeService implements ProbeMediaUseCase {

    private static final Logger log = LoggerFactory.getLogger(MediaProbeService.class);

    private final MediaEnginePort mediaEngine;
    private final ManageBinariesUseCase binariesUseCase;
    private final EventBusPort eventBus;
    private final ExecutorService executor;

    public MediaProbeService(
            MediaEnginePort mediaEngine,
            ManageBinariesUseCase binariesUseCase,
            EventBusPort eventBus,
            ExecutorService executor
    ) {
        this.mediaEngine = Objects.requireNonNull(mediaEngine, "mediaEngine must not be null");
        this.binariesUseCase = Objects.requireNonNull(binariesUseCase, "binariesUseCase must not be null");
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus must not be null");
        this.executor = Objects.requireNonNull(executor, "executor must not be null");
    }

    @Override
    public CompletableFuture<MediaProbeResult> probeAsync(String rawUrl, boolean ignorePlaylist) {
        String normalizedUrl = normalizeAndValidateUrl(rawUrl);

        return CompletableFuture.supplyAsync(() -> {
            BinariesStatus status = ensureYtDlpAvailable();
            eventBus.publish(StatusMessageEvent.info("Fetching media details..."));
            try {
                MediaProbeResult result = mediaEngine.probe(normalizedUrl, ignorePlaylist, status);
                switch (result) {
                    case MediaProbeResult.SingleVideo single -> eventBus.publish(
                            StatusMessageEvent.success("Loaded video: " + single.item().title())
                    );
                    case MediaProbeResult.Playlist playlist -> eventBus.publish(
                            StatusMessageEvent.success(
                                    "Loaded playlist \"" + playlist.playlist().title() + "\" ("
                                            + playlist.playlist().count() + " videos)"
                            )
                    );
                }
                return result;
            } catch (RuntimeException ex) {
                log.warn("Media probe failed for {}: {}", normalizedUrl, ex.getMessage());
                eventBus.publish(StatusMessageEvent.error("Probe failed: " + ex.getMessage()));
                throw ex;
            }
        }, executor);
    }

    private BinariesStatus ensureYtDlpAvailable() {
        BinariesStatus cached = binariesUseCase.getCachedStatus();
        if (cached.ytDlp().isAvailable()) {
            return cached;
        }
        BinariesStatus refreshed = binariesUseCase.refreshStatusAsync().join();
        if (!refreshed.ytDlp().isAvailable()) {
            throw new MediaProbeException(
                    "yt-dlp is not installed yet. Click 'Binaries' in the top bar to automatically download yt-dlp and ffmpeg."
            );
        }
        return refreshed;
    }

    static String normalizeAndValidateUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new MediaProbeException("Please paste a valid YouTube video or playlist URL.");
        }
        String trimmed = rawUrl.trim();
        try {
            URI uri = URI.create(trimmed);
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                throw new MediaProbeException("URL must start with http:// or https://");
            }
            if (uri.getHost() == null || uri.getHost().isBlank()) {
                throw new MediaProbeException("URL is missing a valid hostname.");
            }
            return trimmed;
        } catch (IllegalArgumentException ex) {
            throw new MediaProbeException("Invalid URL format: " + trimmed, ex);
        }
    }
}
