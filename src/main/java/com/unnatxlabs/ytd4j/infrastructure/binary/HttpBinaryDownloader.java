package com.unnatxlabs.ytd4j.infrastructure.binary;

import com.unnatxlabs.ytd4j.domain.exception.BinaryManagementException;
import com.unnatxlabs.ytd4j.domain.model.BinaryDownloadProgress;
import com.unnatxlabs.ytd4j.domain.model.BinaryTool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Streams remote binary releases over HTTPS with live byte-progress reporting and atomic temp swaps.
 */
@Component
public final class HttpBinaryDownloader {

    private static final Logger log = LoggerFactory.getLogger(HttpBinaryDownloader.class);
    private static final int BUFFER_SIZE = 32 * 1024;
    private static final long PROGRESS_THROTTLE_MS = 100L;

    private final HttpClient httpClient;

    public HttpBinaryDownloader() {
        this.httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(20))
                .build();
    }

    public Path download(
            BinaryTool tool,
            URI sourceUri,
            Path destination,
            Consumer<BinaryDownloadProgress> progressCallback
    ) {
        Objects.requireNonNull(tool, "tool must not be null");
        Objects.requireNonNull(sourceUri, "sourceUri must not be null");
        Objects.requireNonNull(destination, "destination must not be null");

        Consumer<BinaryDownloadProgress> callback = (progressCallback != null) ? progressCallback : p -> {};

        log.info("Downloading {} from {}", tool.executableBaseName(), sourceUri);
        callback.accept(new BinaryDownloadProgress(tool, 0, -1, "Connecting to release server..."));

        HttpRequest request = HttpRequest.newBuilder(sourceUri)
                .header("User-Agent", "YTD4j (https://github.com/unnatx-labs/YTD4j)")
                .timeout(Duration.ofMinutes(10))
                .GET()
                .build();

        Path tempFile = null;
        try {
            Path parent = destination.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BinaryManagementException(
                        "HTTP " + response.statusCode() + " while downloading " + tool.executableBaseName()
                );
            }

            long totalBytes = response.headers().firstValueAsLong("Content-Length").orElse(-1L);
            tempFile = destination.resolveSibling(destination.getFileName() + ".download");

            long downloaded = 0L;
            long lastNotify = 0L;
            byte[] buffer = new byte[BUFFER_SIZE];

            try (InputStream in = response.body();
                 OutputStream out = Files.newOutputStream(tempFile)) {
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    downloaded += read;

                    long now = System.currentTimeMillis();
                    if (now - lastNotify >= PROGRESS_THROTTLE_MS) {
                        callback.accept(new BinaryDownloadProgress(
                                tool, downloaded, totalBytes, "Downloading " + tool.executableBaseName() + "..."
                        ));
                        lastNotify = now;
                    }
                }
            }

            callback.accept(new BinaryDownloadProgress(
                    tool, downloaded, totalBytes > 0 ? totalBytes : downloaded, "Finalizing " + tool.executableBaseName() + "..."
            ));
            Files.move(tempFile, destination, StandardCopyOption.REPLACE_EXISTING);
            log.info("Downloaded {} ({} bytes) to {}", tool.executableBaseName(), downloaded, destination);
            return destination;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            deleteQuietly(tempFile);
            throw new BinaryManagementException("Download interrupted for " + tool.executableBaseName(), ex);
        } catch (IOException ex) {
            deleteQuietly(tempFile);
            throw new BinaryManagementException("Failed to download " + tool.executableBaseName() + ": " + ex.getMessage(), ex);
        }
    }

    private static void deleteQuietly(Path file) {
        if (file != null) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException ignored) {
            }
        }
    }
}
