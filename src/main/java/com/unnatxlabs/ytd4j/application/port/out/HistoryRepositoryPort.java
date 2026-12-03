package com.unnatxlabs.ytd4j.application.port.out;

import com.unnatxlabs.ytd4j.domain.model.DownloadHistoryItem;

import java.util.List;

/**
 * Outbound persistence port for reading and writing download history entries.
 */
public interface HistoryRepositoryPort {

    List<DownloadHistoryItem> loadAll();

    void saveAll(List<DownloadHistoryItem> items);
}
