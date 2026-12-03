package com.unnatxlabs.ytd4j.infrastructure.process;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Handle to a live OS process supporting safe, descendant-aware cancellation across platforms.
 */
public final class RunningProcess {

    private static final Logger log = LoggerFactory.getLogger(RunningProcess.class);

    private final Process process;
    private final CompletableFuture<ProcessResult> completionFuture;
    private final AtomicBoolean cancelledFlag;

    RunningProcess(
            Process process,
            CompletableFuture<ProcessResult> completionFuture,
            AtomicBoolean cancelledFlag
    ) {
        this.process = Objects.requireNonNull(process);
        this.completionFuture = Objects.requireNonNull(completionFuture);
        this.cancelledFlag = Objects.requireNonNull(cancelledFlag);
    }

    public long pid() {
        return process.pid();
    }

    public boolean isAlive() {
        return process.isAlive();
    }

    public CompletableFuture<ProcessResult> completion() {
        return completionFuture;
    }

    /**
     * Terminates the process and all child descendants (e.g., ffmpeg spawned by yt-dlp).
     */
    public void cancel() {
        cancelledFlag.set(true);
        terminateProcessTree(process);
    }

    static void terminateProcessTree(Process process) {
        if (process == null || !process.isAlive()) {
            return;
        }
        try {
            List<ProcessHandle> descendants = process.toHandle().descendants().toList();
            for (ProcessHandle child : descendants) {
                child.destroy();
            }
            process.destroy();

            if (!process.waitFor(1500, TimeUnit.MILLISECONDS)) {
                for (ProcessHandle child : descendants) {
                    if (child.isAlive()) {
                        child.destroyForcibly();
                    }
                }
                process.destroyForcibly();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
        } catch (Exception ex) {
            log.warn("Error while terminating process tree for pid {}", process.pid(), ex);
            process.destroyForcibly();
        }
    }
}
