package com.unnatxlabs.ytd4j.application.port.out;

import java.util.concurrent.CompletableFuture;

/**
 * Handle to an active engine download execution allowing asynchronous completion tracking and cancellation.
 */
public interface DownloadHandle {

    CompletableFuture<DownloadOutcome> completion();

    void cancel();
}
