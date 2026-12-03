package com.unnatxlabs.ytd4j.domain.model;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DownloadTaskStateMachineTest {

    private static DownloadSelection sampleSelection() {
        return new DownloadSelection(
                "Sample Video",
                "https://youtu.be/abc",
                "",
                QualityPreset.FHD_1080P,
                "",
                "mp4",
                Path.of("/downloads")
        );
    }

    @Test
    void allowsHappyPathLifecycleTransitions() {
        DownloadTask task = DownloadTask.create(sampleSelection());
        assertThat(task.status()).isEqualTo(DownloadStatus.QUEUED);

        task = task.startDownloading();
        assertThat(task.status()).isEqualTo(DownloadStatus.DOWNLOADING);

        task = task.withProgress(DownloadProgress.postProcessing("Merging streams..."));
        assertThat(task.status()).isEqualTo(DownloadStatus.POST_PROCESSING);

        task = task.markCompleted(Path.of("/downloads/sample.mp4"));
        assertThat(task.status()).isEqualTo(DownloadStatus.COMPLETED);
        assertThat(task.outputFile()).isEqualTo(Path.of("/downloads/sample.mp4"));
        assertThat(task.completedAt()).isNotNull();
    }

    @Test
    void allowsRetryFromFailedOrCancelledStates() {
        DownloadTask failed = DownloadTask.create(sampleSelection())
                .startDownloading()
                .markFailed("Network reset");

        assertThat(failed.status()).isEqualTo(DownloadStatus.FAILED);
        assertThat(failed.errorMessage()).isEqualTo("Network reset");

        DownloadTask retried = failed.requeue();
        assertThat(retried.status()).isEqualTo(DownloadStatus.QUEUED);
        assertThat(retried.errorMessage()).isEmpty();
    }

    @Test
    void rejectsInvalidTransitionsOutOfCompletedState() {
        DownloadTask completed = DownloadTask.create(sampleSelection())
                .startDownloading()
                .markCompleted(Path.of("/downloads/done.mp4"));

        assertThatThrownBy(completed::requeue)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("COMPLETED -> QUEUED");

        assertThatThrownBy(completed::markCancelled)
                .isInstanceOf(IllegalStateException.class);
    }
}
