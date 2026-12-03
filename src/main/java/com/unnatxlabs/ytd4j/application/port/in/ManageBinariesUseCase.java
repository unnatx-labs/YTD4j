package com.unnatxlabs.ytd4j.application.port.in;

import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.BinaryInfo;
import com.unnatxlabs.ytd4j.domain.model.BinaryTool;

import java.util.concurrent.CompletableFuture;

/**
 * Inbound use case for inspecting, downloading, and updating managed yt-dlp and ffmpeg binaries.
 */
public interface ManageBinariesUseCase {

    BinariesStatus getCachedStatus();

    CompletableFuture<BinariesStatus> refreshStatusAsync();

    CompletableFuture<BinariesStatus> installMissingBinariesAsync();

    CompletableFuture<BinaryInfo> installOrUpdateToolAsync(BinaryTool tool);
}
