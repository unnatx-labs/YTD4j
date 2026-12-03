package com.unnatxlabs.ytd4j.infrastructure.ytdlp;

import com.unnatxlabs.ytd4j.application.port.out.MediaEnginePort;
import com.unnatxlabs.ytd4j.domain.exception.MediaProbeException;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.MediaProbeResult;
import com.unnatxlabs.ytd4j.infrastructure.process.ProcessExecutor;
import com.unnatxlabs.ytd4j.infrastructure.process.ProcessRequest;
import com.unnatxlabs.ytd4j.infrastructure.process.ProcessResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Infrastructure adapter executing yt-dlp via ProcessExecutor to probe video and playlist metadata.
 */
@Component
public final class YtDlpMediaEngineAdapter implements MediaEnginePort {

    private static final Logger log = LoggerFactory.getLogger(YtDlpMediaEngineAdapter.class);
    private static final Duration PROBE_TIMEOUT = Duration.ofSeconds(60);

    private final ProcessExecutor processExecutor;
    private final YtDlpJsonParser jsonParser;

    public YtDlpMediaEngineAdapter(ProcessExecutor processExecutor, YtDlpJsonParser jsonParser) {
        this.processExecutor = Objects.requireNonNull(processExecutor, "processExecutor must not be null");
        this.jsonParser = Objects.requireNonNull(jsonParser, "jsonParser must not be null");
    }

    @Override
    public MediaProbeResult probe(String url, boolean ignorePlaylist, BinariesStatus binaries) {
        Objects.requireNonNull(binaries, "binaries must not be null");
        if (!binaries.ytDlp().isAvailable()) {
            throw new MediaProbeException("yt-dlp executable is not available.");
        }

        List<String> command = YtDlpCommandBuilder.buildProbeCommand(
                binaries.ytDlp().executablePath(),
                url,
                ignorePlaylist
        );
        log.info("Probing media URL (ignorePlaylist={}): {}", ignorePlaylist, url);

        ProcessResult result = processExecutor.execute(
                ProcessRequest.builder(command)
                        .timeout(PROBE_TIMEOUT)
                        .build()
        );

        if (result.timedOut()) {
            throw new MediaProbeException("Timed out while fetching media info. Check your internet connection and try again.");
        }
        if (result.cancelled()) {
            throw new MediaProbeException("Media inspection was cancelled.");
        }
        if (!result.isSuccess()) {
            throw new MediaProbeException(extractFriendlyError(result.stderr(), result.exitCode()));
        }

        return jsonParser.parse(result.stdout(), url);
    }

    private static String extractFriendlyError(String stderr, int exitCode) {
        if (stderr == null || stderr.isBlank()) {
            return "yt-dlp failed to inspect URL (exit code " + exitCode + ").";
        }
        String lastErrorLine = stderr.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .reduce((first, second) -> second)
                .orElse(stderr.trim());
        return lastErrorLine.replaceFirst("^ERROR:\\s*", "");
    }
}
