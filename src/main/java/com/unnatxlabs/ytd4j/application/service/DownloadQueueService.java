package com.unnatxlabs.ytd4j.application.service;

import com.unnatxlabs.ytd4j.application.port.in.DownloadQueueUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageBinariesUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageHistoryUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageSettingsUseCase;
import com.unnatxlabs.ytd4j.application.port.out.DownloadHandle;
import com.unnatxlabs.ytd4j.application.port.out.DownloadOutcome;
import com.unnatxlabs.ytd4j.application.port.out.EventBusPort;
import com.unnatxlabs.ytd4j.application.port.out.MediaEnginePort;
import com.unnatxlabs.ytd4j.domain.event.DownloadQueueChangedEvent;
import com.unnatxlabs.ytd4j.domain.event.DownloadTaskUpdatedEvent;
import com.unnatxlabs.ytd4j.domain.event.StatusMessageEvent;
import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.DownloadProgress;
import com.unnatxlabs.ytd4j.domain.model.DownloadSelection;
import com.unnatxlabs.ytd4j.domain.model.DownloadStatus;
import com.unnatxlabs.ytd4j.domain.model.DownloadTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutorService;

/**
 * Pure Java concurrent download queue orchestrator enforcing max concurrency, state transitions, cancellation, and retry.
 */
public final class DownloadQueueService implements DownloadQueueUseCase {

    private static final Logger log = LoggerFactory.getLogger(DownloadQueueService.class);

    private final MediaEnginePort mediaEngine;
    private final ManageSettingsUseCase settingsUseCase;
    private final ManageBinariesUseCase binariesUseCase;
    private final ManageHistoryUseCase historyUseCase;
    private final EventBusPort eventBus;
    private final ExecutorService executor;

    private final Object lock = new Object();
    private final Map<String, DownloadTask> tasks = new LinkedHashMap<>();
    private final Set<String> runningTaskIds = new HashSet<>();
    private final Map<String, DownloadHandle> activeHandles = new HashMap<>();

    public DownloadQueueService(
            MediaEnginePort mediaEngine,
            ManageSettingsUseCase settingsUseCase,
            ManageBinariesUseCase binariesUseCase,
            ManageHistoryUseCase historyUseCase,
            EventBusPort eventBus,
            ExecutorService executor
    ) {
        this.mediaEngine = Objects.requireNonNull(mediaEngine, "mediaEngine must not be null");
        this.settingsUseCase = Objects.requireNonNull(settingsUseCase, "settingsUseCase must not be null");
        this.binariesUseCase = Objects.requireNonNull(binariesUseCase, "binariesUseCase must not be null");
        this.historyUseCase = Objects.requireNonNull(historyUseCase, "historyUseCase must not be null");
        this.eventBus = Objects.requireNonNull(eventBus, "eventBus must not be null");
        this.executor = Objects.requireNonNull(executor, "executor must not be null");
    }

    @Override
    public List<DownloadTask> getTasks() {
        synchronized (lock) {
            return List.copyOf(tasks.values());
        }
    }

    @Override
    public List<DownloadTask> enqueue(List<DownloadSelection> selections) {
        Objects.requireNonNull(selections, "selections must not be null");
        if (selections.isEmpty()) {
            return List.of();
        }

        List<DownloadTask> created = new ArrayList<>(selections.size());
        List<DownloadTask> snapshot;
        synchronized (lock) {
            for (DownloadSelection selection : selections) {
                DownloadTask task = DownloadTask.create(selection);
                tasks.put(task.id(), task);
                created.add(task);
            }
            snapshot = List.copyOf(tasks.values());
        }

        eventBus.publish(DownloadQueueChangedEvent.of(snapshot));
        eventBus.publish(StatusMessageEvent.info(
                created.size() == 1
                        ? "Queued download: " + created.getFirst().selection().title()
                        : "Queued " + created.size() + " downloads"
        ));

        dispatchPendingTasks();
        return List.copyOf(created);
    }

    @Override
    public void cancelTask(String taskId) {
        if (taskId == null) {
            return;
        }
        DownloadHandle handleToCancel = null;
        DownloadTask updatedTask = null;

        synchronized (lock) {
            DownloadTask current = tasks.get(taskId);
            if (current == null || current.status().isFinished()) {
                return;
            }
            updatedTask = current.markCancelled();
            tasks.put(taskId, updatedTask);
            handleToCancel = activeHandles.remove(taskId);
            runningTaskIds.remove(taskId);
        }

        if (handleToCancel != null) {
            handleToCancel.cancel();
        }
        eventBus.publish(DownloadTaskUpdatedEvent.of(updatedTask));
        eventBus.publish(StatusMessageEvent.warning("Cancelled: " + updatedTask.selection().title()));
        dispatchPendingTasks();
    }

    @Override
    public void retryTask(String taskId) {
        if (taskId == null) {
            return;
        }
        DownloadTask requeued = null;
        synchronized (lock) {
            DownloadTask current = tasks.get(taskId);
            if (current == null || !current.status().canTransitionTo(DownloadStatus.QUEUED)) {
                return;
            }
            requeued = current.requeue();
            tasks.put(taskId, requeued);
        }
        eventBus.publish(DownloadTaskUpdatedEvent.of(requeued));
        eventBus.publish(StatusMessageEvent.info("Retrying: " + requeued.selection().title()));
        dispatchPendingTasks();
    }

    @Override
    public void removeTask(String taskId) {
        if (taskId == null) {
            return;
        }
        DownloadHandle handleToCancel;
        List<DownloadTask> snapshot;
        synchronized (lock) {
            if (!tasks.containsKey(taskId)) {
                return;
            }
            tasks.remove(taskId);
            handleToCancel = activeHandles.remove(taskId);
            runningTaskIds.remove(taskId);
            snapshot = List.copyOf(tasks.values());
        }

        if (handleToCancel != null) {
            handleToCancel.cancel();
        }
        eventBus.publish(DownloadQueueChangedEvent.of(snapshot));
        dispatchPendingTasks();
    }

    @Override
    public void clearFinished() {
        List<DownloadTask> snapshot;
        int removed = 0;
        synchronized (lock) {
            var it = tasks.entrySet().iterator();
            while (it.hasNext()) {
                if (it.next().getValue().status().isFinished()) {
                    it.remove();
                    removed++;
                }
            }
            snapshot = List.copyOf(tasks.values());
        }
        if (removed > 0) {
            eventBus.publish(DownloadQueueChangedEvent.of(snapshot));
            eventBus.publish(StatusMessageEvent.info("Cleared " + removed + " finished item(s)"));
        }
    }

    @Override
    public void cancelAllActive() {
        List<DownloadHandle> handlesToCancel = new ArrayList<>();
        List<DownloadTask> cancelledTasks = new ArrayList<>();

        synchronized (lock) {
            for (Map.Entry<String, DownloadTask> entry : tasks.entrySet()) {
                DownloadTask current = entry.getValue();
                if (!current.status().isFinished()) {
                    DownloadTask cancelled = current.markCancelled();
                    entry.setValue(cancelled);
                    cancelledTasks.add(cancelled);
                }
            }
            handlesToCancel.addAll(activeHandles.values());
            activeHandles.clear();
            runningTaskIds.clear();
        }

        for (DownloadHandle handle : handlesToCancel) {
            try {
                handle.cancel();
            } catch (Exception ex) {
                log.warn("Failed to cancel active download handle", ex);
            }
        }
        for (DownloadTask cancelled : cancelledTasks) {
            eventBus.publish(DownloadTaskUpdatedEvent.of(cancelled));
        }
    }

    private void dispatchPendingTasks() {
        int maxConcurrent = settingsUseCase.getSettings().maxConcurrentDownloads();
        List<DownloadTask> toLaunch = new ArrayList<>();

        synchronized (lock) {
            for (Map.Entry<String, DownloadTask> entry : tasks.entrySet()) {
                if (runningTaskIds.size() >= maxConcurrent) {
                    break;
                }
                DownloadTask task = entry.getValue();
                if (task.status() == DownloadStatus.QUEUED) {
                    DownloadTask started = task.startDownloading();
                    entry.setValue(started);
                    runningTaskIds.add(started.id());
                    toLaunch.add(started);
                }
            }
        }

        for (DownloadTask task : toLaunch) {
            eventBus.publish(DownloadTaskUpdatedEvent.of(task));
            executor.submit(() -> launchTask(task));
        }
    }

    private void launchTask(DownloadTask task) {
        try {
            AppSettings settings = settingsUseCase.getSettings();
            BinariesStatus binaries = resolveBinaries();
            if (!binaries.ytDlp().isAvailable()) {
                finishTask(task.id(), DownloadOutcome.failed("yt-dlp is not installed. Open Binaries to install."), null);
                return;
            }
            if (requiresFfmpeg(task) && !binaries.ffmpeg().isAvailable()) {
                finishTask(task.id(), DownloadOutcome.failed("ffmpeg is required for audio extraction/merging. Open Binaries to install."), null);
                return;
            }

            // Ensure task wasn't cancelled while resolving binaries
            synchronized (lock) {
                if (!runningTaskIds.contains(task.id())) {
                    return;
                }
            }

            DownloadHandle handle = mediaEngine.startDownload(
                    task,
                    settings,
                    binaries,
                    progress -> updateProgress(task.id(), progress)
            );

            boolean cancelImmediately = false;
            synchronized (lock) {
                if (!runningTaskIds.contains(task.id())) {
                    cancelImmediately = true;
                } else {
                    activeHandles.put(task.id(), handle);
                }
            }
            if (cancelImmediately) {
                handle.cancel();
                return;
            }

            handle.completion().whenComplete((outcome, err) -> finishTask(task.id(), outcome, err));
        } catch (Exception ex) {
            log.error("Unexpected failure launching download {}", task.id(), ex);
            finishTask(task.id(), DownloadOutcome.failed(ex.getMessage()), ex);
        }
    }

    private void updateProgress(String taskId, DownloadProgress progress) {
        DownloadTask updated = null;
        synchronized (lock) {
            DownloadTask current = tasks.get(taskId);
            if (current == null || !current.status().isActive()) {
                return;
            }
            updated = current.withProgress(progress);
            tasks.put(taskId, updated);
        }
        eventBus.publish(DownloadTaskUpdatedEvent.of(updated));
    }

    private void finishTask(String taskId, DownloadOutcome outcome, Throwable err) {
        DownloadTask updated = null;
        synchronized (lock) {
            activeHandles.remove(taskId);
            runningTaskIds.remove(taskId);

            DownloadTask current = tasks.get(taskId);
            if (current == null || current.status().isFinished()) {
                // Already removed or cancelled explicitly
                dispatchAfterLock();
                return;
            }

            if (err != null) {
                Throwable root = err.getCause() != null ? err.getCause() : err;
                updated = current.markFailed(root.getMessage() != null ? root.getMessage() : root.toString());
            } else if (outcome == null) {
                updated = current.markFailed("Download terminated unexpectedly.");
            } else if (outcome.cancelled()) {
                updated = current.markCancelled();
            } else if (outcome.success()) {
                updated = current.markCompleted(outcome.outputFile());
            } else {
                updated = current.markFailed(outcome.errorMessage());
            }
            tasks.put(taskId, updated);
        }

        eventBus.publish(DownloadTaskUpdatedEvent.of(updated));
        if (updated.status() == DownloadStatus.COMPLETED) {
            try {
                historyUseCase.recordCompletion(updated);
            } catch (Exception ex) {
                log.warn("Unable to record completed download in history", ex);
            }
            eventBus.publish(StatusMessageEvent.success("Completed: " + updated.selection().title()));
        } else if (updated.status() == DownloadStatus.FAILED) {
            eventBus.publish(StatusMessageEvent.error("Failed: " + updated.selection().title()));
        }

        dispatchPendingTasks();
    }

    private void dispatchAfterLock() {
        executor.submit(this::dispatchPendingTasks);
    }

    private BinariesStatus resolveBinaries() {
        BinariesStatus status = binariesUseCase.getCachedStatus();
        if (status.allReady()) {
            return status;
        }
        return binariesUseCase.refreshStatusAsync().join();
    }

    private static boolean requiresFfmpeg(DownloadTask task) {
        return task.selection().preset().isAudioOnly();
    }
}
