package com.unnatxlabs.ytd4j.application.port.out;

import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.DownloadProgress;
import com.unnatxlabs.ytd4j.domain.model.DownloadTask;
import com.unnatxlabs.ytd4j.domain.model.MediaProbeResult;

import java.util.function.Consumer;

/**
 * Outbound engine port abstracting CLI interactions with yt-dlp and ffmpeg.
 */
public interface MediaEnginePort {

    MediaProbeResult probe(String url, boolean ignorePlaylist, BinariesStatus binaries);

    DownloadHandle startDownload(
            DownloadTask task,
            AppSettings settings,
            BinariesStatus binaries,
            Consumer<DownloadProgress> progressConsumer
    );
}
