package com.unnatxlabs.ytd4j.application.service;

import com.unnatxlabs.ytd4j.application.port.in.ManageBinariesUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageHistoryUseCase;
import com.unnatxlabs.ytd4j.application.port.in.ManageSettingsUseCase;
import com.unnatxlabs.ytd4j.application.port.out.DownloadHandle;
import com.unnatxlabs.ytd4j.application.port.out.DownloadOutcome;
import com.unnatxlabs.ytd4j.application.port.out.EventBusPort;
import com.unnatxlabs.ytd4j.application.port.out.MediaEnginePort;
import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.AppTheme;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.BinaryInfo;
import com.unnatxlabs.ytd4j.domain.model.BinarySource;
import com.unnatxlabs.ytd4j.domain.model.BinaryTool;
import com.unnatxlabs.ytd4j.domain.model.DownloadSelection;
import com.unnatxlabs.ytd4j.domain.model.DownloadStatus;
import com.unnatxlabs.ytd4j.domain.model.DownloadTask;
import com.unnatxlabs.ytd4j.domain.model.QualityPreset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DownloadQueueServiceTest {

    @Mock
    private MediaEnginePort mediaEngine;

    @Mock
    private ManageSettingsUseCase settingsUseCase;

    @Mock
    private ManageBinariesUseCase binariesUseCase;

    @Mock
    private ManageHistoryUseCase historyUseCase;

    @Mock
    private EventBusPort eventBus;

    private ExecutorService executor;
    private DownloadQueueService queueService;

    @BeforeEach
    void setUp() {
        executor = Executors.newVirtualThreadPerTaskExecutor();
        AppSettings settings = new AppSettings(
                "/downloads", AppTheme.DARK, 2, "%(title)s.%(ext)s",
                true, true, "", "", false, "en.*", ""
        );
        BinariesStatus ready = new BinariesStatus(
                new BinaryInfo(BinaryTool.YT_DLP, BinarySource.MANAGED, Path.of("/bin/yt-dlp"), "2026.11"),
                new BinaryInfo(BinaryTool.FFMPEG, BinarySource.MANAGED, Path.of("/bin/ffmpeg"), "7.1")
        );
        lenient().when(settingsUseCase.getSettings()).thenReturn(settings);
        lenient().when(binariesUseCase.getCachedStatus()).thenReturn(ready);

        queueService = new DownloadQueueService(
                mediaEngine, settingsUseCase, binariesUseCase, historyUseCase, eventBus, executor
        );
    }

    @AfterEach
    void tearDown() {
        queueService.cancelAllActive();
        executor.close();
    }

    @Test
    void enforcesMaxConcurrencyAndAdvancesQueueOnCompletion() throws Exception {
        Map<String, CompletableFuture<DownloadOutcome>> futures = new ConcurrentHashMap<>();
        CountDownLatch twoStarted = new CountDownLatch(2);
        CountDownLatch thirdStarted = new CountDownLatch(3);

        when(mediaEngine.startDownload(any(), any(), any(), any())).thenAnswer(inv -> {
            DownloadTask task = inv.getArgument(0);
            CompletableFuture<DownloadOutcome> future = new CompletableFuture<>();
            futures.put(task.id(), future);
            twoStarted.countDown();
            thirdStarted.countDown();
            return new DownloadHandle() {
                @Override
                public CompletableFuture<DownloadOutcome> completion() {
                    return future;
                }

                @Override
                public void cancel() {
                    future.complete(DownloadOutcome.ofCancelled());
                }
            };
        });

        List<DownloadTask> enqueued = queueService.enqueue(List.of(
                selection("Video 1"),
                selection("Video 2"),
                selection("Video 3")
        ));

        assertThat(twoStarted.await(3, TimeUnit.SECONDS)).isTrue();
        // Give virtual threads a brief moment to prove #3 does NOT start prematurely
        Thread.sleep(100);
        assertThat(futures).hasSize(2);

        List<DownloadTask> snapshot = queueService.getTasks();
        assertThat(snapshot.get(0).status()).isEqualTo(DownloadStatus.DOWNLOADING);
        assertThat(snapshot.get(1).status()).isEqualTo(DownloadStatus.DOWNLOADING);
        assertThat(snapshot.get(2).status()).isEqualTo(DownloadStatus.QUEUED);

        // Complete task 1 -> task 3 must automatically start
        futures.get(enqueued.get(0).id()).complete(DownloadOutcome.completed(Path.of("/downloads/v1.mp4")));
        assertThat(thirdStarted.await(3, TimeUnit.SECONDS)).isTrue();

        // Complete remaining tasks
        futures.get(enqueued.get(1).id()).complete(DownloadOutcome.completed(Path.of("/downloads/v2.mp4")));
        futures.get(enqueued.get(2).id()).complete(DownloadOutcome.completed(Path.of("/downloads/v3.mp4")));

        awaitCondition(() -> queueService.getTasks().stream().allMatch(t -> t.status() == DownloadStatus.COMPLETED));
        verify(historyUseCase, times(3)).recordCompletion(any(DownloadTask.class));
        queueService.clearFinished();
        assertThat(queueService.getTasks()).isEmpty();
    }

    @Test
    void supportsLiveCancellationAndRetry() throws Exception {
        AtomicBoolean cancelledCalled = new AtomicBoolean(false);
        CountDownLatch firstStarted = new CountDownLatch(1);
        CountDownLatch retryStarted = new CountDownLatch(2);

        when(mediaEngine.startDownload(any(), any(), any(), any())).thenAnswer(inv -> {
            CompletableFuture<DownloadOutcome> future = new CompletableFuture<>();
            firstStarted.countDown();
            retryStarted.countDown();
            if (retryStarted.getCount() == 0) {
                future.complete(DownloadOutcome.completed(Path.of("/downloads/retried.mp4")));
            }
            return new DownloadHandle() {
                @Override
                public CompletableFuture<DownloadOutcome> completion() {
                    return future;
                }

                @Override
                public void cancel() {
                    cancelledCalled.set(true);
                    future.complete(DownloadOutcome.ofCancelled());
                }
            };
        });

        DownloadTask task = queueService.enqueue(List.of(selection("Retryable Video"))).getFirst();
        assertThat(firstStarted.await(3, TimeUnit.SECONDS)).isTrue();

        queueService.cancelTask(task.id());
        awaitCondition(() -> queueService.getTasks().getFirst().status() == DownloadStatus.CANCELLED);
        awaitCondition(cancelledCalled::get);

        queueService.retryTask(task.id());
        assertThat(retryStarted.await(3, TimeUnit.SECONDS)).isTrue();
        awaitCondition(() -> queueService.getTasks().getFirst().status() == DownloadStatus.COMPLETED);
    }

    private static DownloadSelection selection(String title) {
        return new DownloadSelection(
                title,
                "https://youtu.be/" + title.replace(" ", ""),
                "",
                QualityPreset.FHD_1080P,
                "",
                "mp4",
                Path.of("/downloads")
        );
    }

    private static void awaitCondition(java.util.function.BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 3000;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(25);
        }
        assertThat(condition.getAsBoolean()).isTrue();
    }
}
