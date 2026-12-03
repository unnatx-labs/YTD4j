package com.unnatxlabs.ytd4j.application.port.in;

import com.unnatxlabs.ytd4j.domain.model.MediaProbeResult;

import java.util.concurrent.CompletableFuture;

/**
 * Inbound use case for inspecting a single video or playlist URL.
 */
public interface ProbeMediaUseCase {

    default CompletableFuture<MediaProbeResult> probeAsync(String url) {
        return probeAsync(url, false);
    }

    CompletableFuture<MediaProbeResult> probeAsync(String url, boolean ignorePlaylist);
}
