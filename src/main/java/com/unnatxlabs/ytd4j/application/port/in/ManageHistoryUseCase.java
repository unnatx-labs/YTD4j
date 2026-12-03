package com.unnatxlabs.ytd4j.application.port.in;

import com.unnatxlabs.ytd4j.domain.model.DownloadHistoryItem;
import com.unnatxlabs.ytd4j.domain.model.DownloadTask;

import java.util.List;

/**
 * Inbound use case managing persistent completed download history.
 */
public interface ManageHistoryUseCase {

    List<DownloadHistoryItem> getHistory();

    void recordCompletion(DownloadTask completedTask);

    void removeEntry(String id);

    void clearHistory();
}
