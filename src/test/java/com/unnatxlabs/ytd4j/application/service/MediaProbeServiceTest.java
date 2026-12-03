package com.unnatxlabs.ytd4j.application.service;

import com.unnatxlabs.ytd4j.application.port.in.ManageBinariesUseCase;
import com.unnatxlabs.ytd4j.application.port.out.EventBusPort;
import com.unnatxlabs.ytd4j.application.port.out.MediaEnginePort;
import com.unnatxlabs.ytd4j.domain.event.StatusMessageEvent;
import com.unnatxlabs.ytd4j.domain.exception.MediaProbeException;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.BinaryInfo;
import com.unnatxlabs.ytd4j.domain.model.BinarySource;
import com.unnatxlabs.ytd4j.domain.model.BinaryTool;
import com.unnatxlabs.ytd4j.domain.model.MediaItem;
import com.unnatxlabs.ytd4j.domain.model.MediaProbeResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MediaProbeServiceTest {

    @Mock
    private MediaEnginePort mediaEngine;

    @Mock
    private ManageBinariesUseCase binariesUseCase;

    @Mock
    private EventBusPort eventBus;

    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    @AfterEach
    void tearDown() {
        executor.close();
    }

    @Test
    void rejectsInvalidUrlsSynchronously() {
        MediaProbeService service = new MediaProbeService(mediaEngine, binariesUseCase, eventBus, executor);

        assertThatThrownBy(() -> service.probeAsync("not-a-url", false))
                .isInstanceOf(MediaProbeException.class)
                .hasMessageContaining("http:// or https://");
    }

    @Test
    void failsWithHelpfulMessageWhenYtDlpIsMissing() {
        when(binariesUseCase.getCachedStatus()).thenReturn(BinariesStatus.unknown());
        when(binariesUseCase.refreshStatusAsync()).thenReturn(CompletableFuture.completedFuture(BinariesStatus.unknown()));

        MediaProbeService service = new MediaProbeService(mediaEngine, binariesUseCase, eventBus, executor);

        assertThatThrownBy(() -> service.probeAsync("https://youtu.be/dQw4w9WgXcQ", false).join())
                .isInstanceOf(CompletionException.class)
                .hasCauseInstanceOf(MediaProbeException.class)
                .hasMessageContaining("yt-dlp is not installed");
    }

    @Test
    void probesVideoAndPublishesSuccessStatus() {
        BinariesStatus ready = new BinariesStatus(
                new BinaryInfo(BinaryTool.YT_DLP, BinarySource.MANAGED, Path.of("/bin/yt-dlp"), "2026.11"),
                new BinaryInfo(BinaryTool.FFMPEG, BinarySource.MANAGED, Path.of("/bin/ffmpeg"), "7.1")
        );
        MediaProbeResult expected = new MediaProbeResult.SingleVideo(
                new MediaItem("abc", "Test Video", "unnatx-labs", "https://youtu.be/abc", "", 120, 500, false, List.of())
        );

        when(binariesUseCase.getCachedStatus()).thenReturn(ready);
        when(mediaEngine.probe("https://youtu.be/abc", true, ready)).thenReturn(expected);

        MediaProbeService service = new MediaProbeService(mediaEngine, binariesUseCase, eventBus, executor);
        MediaProbeResult actual = service.probeAsync("https://youtu.be/abc", true).join();

        assertThat(actual).isEqualTo(expected);
        verify(eventBus, atLeastOnce()).publish(any(StatusMessageEvent.class));
    }
}
