package com.unnatxlabs.ytd4j.infrastructure.ytdlp;

import com.unnatxlabs.ytd4j.application.port.out.DownloadHandle;
import com.unnatxlabs.ytd4j.application.port.out.DownloadOutcome;
import com.unnatxlabs.ytd4j.application.port.out.MediaEnginePort;
import com.unnatxlabs.ytd4j.domain.exception.MediaProbeException;
import com.unnatxlabs.ytd4j.domain.exception.Ytd4jException;
import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.DownloadProgress;
import com.unnatxlabs.ytd4j.domain.model.DownloadTask;
import com.unnatxlabs.ytd4j.domain.model.MediaProbeResult;
import com.unnatxlabs.ytd4j.infrastructure.process.ProcessExecutor;
import com.unnatxlabs.ytd4j.infrastructure.process.ProcessRequest;
import com.unnatxlabs.ytd4j.infrastructure.process.ProcessResult;
import com.unnatxlabs.ytd4j.infrastructure.process.RunningProcess;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Infrastructure adapter executing yt-dlp via ProcessExecutor for media probing and live downloads.
 */
@Component
public final class YtDlpMediaEngineAdapter implements MediaEnginePort {

    private static final Logger log = LoggerFactory.getLogger(YtDlpMediaEngineAdapter.class);
    private static final Duration PROBE_TIMEOUT = Duration.ofSeconds(60);

    private final ProcessExecutor processExecutor;
    private final YtDlpJsonParser jsonParser;
    private final YtDlpProgressParser progressParser;

    public YtDlpMediaEngineAdapter(
            ProcessExecutor processExecutor,
            YtDlpJsonParser jsonParser,
            YtDlpProgressParser progressParser
    ) {
        this.processExecutor = Objects.requireNonNull(processExecutor, "processExecutor must not be null");
        this.jsonParser = Objects.requireNonNull(jsonParser, "jsonParser must not be null");
        this.progressParser = Objects.requireNonNull(progressParser, "progressParser must not be null");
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

    @Override
    public DownloadHandle startDownload(
            DownloadTask task,
            AppSettings settings,
            BinariesStatus binaries,
            Consumer<DownloadProgress> progressConsumer
    ) {
        Objects.requireNonNull(task, "task must not be null");
        Objects.requireNonNull(settings, "settings must not be null");
        Objects.requireNonNull(binaries, "binaries must not be null");

        Path outputDir = task.selection().outputDirectory();
        try {
            Files.createDirectories(outputDir);
        } catch (IOException ex) {
            throw new Ytd4jException("Unable to create download directory: " + outputDir, ex);
        }

        List<String> command = YtDlpCommandBuilder.buildDownloadCommand(task.selection(), settings, binaries);
        log.info("Starting download task {}: {}", task.id(), task.selection().title());

        Consumer<DownloadProgress> consumer = progressConsumer != null ? progressConsumer : p -> {};
        AtomicReference<Path> resolvedOutputFile = new AtomicReference<>();

        RunningProcess runningProcess = processExecutor.start(
                ProcessRequest.builder(command)
                        .captureOutput(true)
                        .onStdoutLine(line -> handleOutputLine(line, consumer, resolvedOutputFile))
                        .onStderrLine(line -> handleOutputLine(line, consumer, resolvedOutputFile))
                        .build()
        );

        CompletableFuture<DownloadOutcome> outcomeFuture = runningProcess.completion().thenApply(result -> {
            if (result.cancelled()) {
                return DownloadOutcome.ofCancelled();
            }
            if (result.isSuccess()) {
                Path file = resolvedOutputFile.get();
                return DownloadOutcome.completed(file != null ? file : outputDir);
            }
            return DownloadOutcome.failed(extractFriendlyError(result.stderr(), result.exitCode()));
        });

        return new DownloadHandle() {
            @Override
            public CompletableFuture<DownloadOutcome> completion() {
                return outcomeFuture;
            }

            @Override
            public void cancel() {
                runningProcess.cancel();
            }
        };
    }

    private void handleOutputLine(
            String line,
            Consumer<DownloadProgress> progressConsumer,
            AtomicReference<Path> outputFileRef
    ) {
        progressParser.parseOutputFile(line).ifPresent(outputFileRef::set);
        progressParser.parseProgress(line).ifPresent(progressConsumer);
    }

    private static String extractFriendlyError(String stderr, int exitCode) {
        if (stderr == null || stderr.isBlank()) {
            return "yt-dlp failed with exit code " + exitCode + ".";
        }
        String lastErrorLine = stderr.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .reduce((first, second) -> second)
                .orElse(stderr.trim());
        return lastErrorLine.replaceFirst("^ERROR:\\s*", "");
    }
}
