package com.unnatxlabs.ytd4j.application.port.in;

import com.unnatxlabs.ytd4j.domain.model.DownloadSelection;
import com.unnatxlabs.ytd4j.domain.model.DownloadTask;

import java.util.List;

/**
 * Inbound use case managing the concurrent download queue lifecycle.
 */
public interface DownloadQueueUseCase {

    List<DownloadTask> getTasks();

    List<DownloadTask> enqueue(List<DownloadSelection> selections);

    void cancelTask(String taskId);

    void retryTask(String taskId);

    void removeTask(String taskId);

    void clearFinished();

    void cancelAllActive();
}
