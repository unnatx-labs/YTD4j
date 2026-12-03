package com.unnatxlabs.ytd4j.infrastructure.process;

import com.unnatxlabs.ytd4j.domain.exception.ProcessExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Robust cross-platform process runner with concurrent stdout/stderr streaming, timeout enforcement,
 * and automatic descendant cleanup on cancellation or application shutdown.
 */
@Component
public final class ProcessExecutor implements DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(ProcessExecutor.class);

    private final Set<Process> activeProcesses = ConcurrentHashMap.newKeySet();
    private final ExecutorService streamExecutor = Executors.newVirtualThreadPerTaskExecutor();

    /**
     * Starts a process asynchronously and returns a cancellable handle.
     */
    public RunningProcess start(ProcessRequest request) {
        Objects.requireNonNull(request, "request must not be null");

        ProcessBuilder pb = new ProcessBuilder(request.command());
        if (request.workingDirectory() != null) {
            pb.directory(request.workingDirectory().toFile());
        }
        if (!request.environment().isEmpty()) {
            pb.environment().putAll(request.environment());
        }

        Instant startedAt = Instant.now();
        Process process;
        try {
            log.debug("Starting process: {}", request.command());
            process = pb.start();
        } catch (IOException ex) {
            throw new ProcessExecutionException("Failed to start process: " + request.command().getFirst(), ex);
        }

        activeProcesses.add(process);
        AtomicBoolean cancelled = new AtomicBoolean(false);
        AtomicBoolean timedOut = new AtomicBoolean(false);

        StringBuilder stdoutBuffer = new StringBuilder();
        StringBuilder stderrBuffer = new StringBuilder();

        CompletableFuture<Void> stdoutFuture = CompletableFuture.runAsync(
                () -> consumeStream(process.getInputStream(), request.stdoutConsumer(), request.captureOutput() ? stdoutBuffer : null),
                streamExecutor
        );
        CompletableFuture<Void> stderrFuture = CompletableFuture.runAsync(
                () -> consumeStream(process.getErrorStream(), request.stderrConsumer(), request.captureOutput() ? stderrBuffer : null),
                streamExecutor
        );

        CompletableFuture<ProcessResult> completion = CompletableFuture.supplyAsync(() -> {
            try {
                int exitCode;
                if (request.timeout() != null) {
                    boolean finished = process.waitFor(request.timeout().toMillis(), TimeUnit.MILLISECONDS);
                    if (!finished) {
                        timedOut.set(true);
                        log.warn("Process timed out after {}: {}", request.timeout(), request.command().getFirst());
                        RunningProcess.terminateProcessTree(process);
                        exitCode = -1;
                    } else {
                        exitCode = process.exitValue();
                    }
                } else {
                    exitCode = process.waitFor();
                }

                awaitQuietly(stdoutFuture);
                awaitQuietly(stderrFuture);

                Duration elapsed = Duration.between(startedAt, Instant.now());
                return new ProcessResult(
                        exitCode,
                        stdoutBuffer.toString(),
                        stderrBuffer.toString(),
                        cancelled.get(),
                        timedOut.get(),
                        elapsed
                );
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                cancelled.set(true);
                RunningProcess.terminateProcessTree(process);
                return new ProcessResult(
                        -1,
                        stdoutBuffer.toString(),
                        stderrBuffer.toString(),
                        true,
                        false,
                        Duration.between(startedAt, Instant.now())
                );
            } finally {
                activeProcesses.remove(process);
            }
        }, streamExecutor);

        return new RunningProcess(process, completion, cancelled);
    }

    /**
     * Executes a process and blocks until completion or timeout.
     */
    public ProcessResult execute(ProcessRequest request) {
        return start(request).completion().join();
    }

    @Override
    public void destroy() {
        shutdownAll();
    }

    public void shutdownAll() {
        if (!activeProcesses.isEmpty()) {
            log.info("Terminating {} active child process(es) during shutdown...", activeProcesses.size());
            for (Process process : activeProcesses) {
                RunningProcess.terminateProcessTree(process);
            }
            activeProcesses.clear();
        }
        streamExecutor.close();
    }

    private static void consumeStream(InputStream stream, Consumer<String> lineConsumer, StringBuilder buffer) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (buffer != null) {
                    if (!buffer.isEmpty()) {
                        buffer.append('\n');
                    }
                    buffer.append(line);
                }
                try {
                    lineConsumer.accept(line);
                } catch (RuntimeException ex) {
                    log.warn("Error in process output line consumer", ex);
                }
            }
        } catch (IOException ex) {
            log.trace("Process output stream closed: {}", ex.getMessage());
        }
    }

    private static void awaitQuietly(CompletableFuture<Void> future) {
        try {
            future.get(3, TimeUnit.SECONDS);
        } catch (Exception ignored) {
            future.cancel(true);
        }
    }
}
