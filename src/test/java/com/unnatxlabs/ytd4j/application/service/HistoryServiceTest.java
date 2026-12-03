package com.unnatxlabs.ytd4j.application.service;

import com.unnatxlabs.ytd4j.application.port.out.EventBusPort;
import com.unnatxlabs.ytd4j.application.port.out.HistoryRepositoryPort;
import com.unnatxlabs.ytd4j.domain.event.HistoryChangedEvent;
import com.unnatxlabs.ytd4j.domain.model.DownloadHistoryItem;
import com.unnatxlabs.ytd4j.domain.model.DownloadSelection;
import com.unnatxlabs.ytd4j.domain.model.DownloadTask;
import com.unnatxlabs.ytd4j.domain.model.QualityPreset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoryServiceTest {

    @Mock
    private HistoryRepositoryPort repository;

    @Mock
    private EventBusPort eventBus;

    @Test
    void recordsNewestFirstResolvesFileSizeAndSupportsRemoveAndClear(@TempDir Path tempDir) throws Exception {
        when(repository.loadAll()).thenReturn(List.of());
        HistoryService service = new HistoryService(repository, eventBus);

        Path outputFile = tempDir.resolve("video1.mp4");
        Files.write(outputFile, new byte[2048]);

        DownloadTask task1 = completedTask("First Video", "https://youtu.be/1", outputFile);
        DownloadTask task2 = completedTask("Second Video", "https://youtu.be/2", tempDir.resolve("missing.mp4"));

        service.recordCompletion(task1);
        service.recordCompletion(task2);

        List<DownloadHistoryItem> history = service.getHistory();
        assertThat(history).hasSize(2);
        assertThat(history.get(0).title()).isEqualTo("Second Video");
        assertThat(history.get(0).fileSizeBytes()).isEqualTo(-1L);
        assertThat(history.get(1).title()).isEqualTo("First Video");
        assertThat(history.get(1).fileSizeBytes()).isEqualTo(2048L);
        assertThat(history.get(1).outputFilePath()).isEqualTo(outputFile.toString());

        service.removeEntry(history.get(0).id());
        assertThat(service.getHistory()).hasSize(1);
        assertThat(service.getHistory().getFirst().title()).isEqualTo("First Video");

        service.clearHistory();
        assertThat(service.getHistory()).isEmpty();

        verify(eventBus, atLeastOnce()).publish(any(HistoryChangedEvent.class));
        verify(repository, atLeastOnce()).saveAll(any());
    }

    private static DownloadTask completedTask(String title, String url, Path outputFile) {
        DownloadSelection selection = new DownloadSelection(
                title, url, "", QualityPreset.FHD_1080P, "", "mp4", outputFile.getParent()
        );
        return DownloadTask.create(selection)
                .startDownloading()
                .markCompleted(outputFile);
    }
}
