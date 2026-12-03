package com.unnatxlabs.ytd4j.infrastructure.ytdlp;

import com.unnatxlabs.ytd4j.domain.model.DownloadProgress;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class YtDlpProgressParserTest {

    private final YtDlpProgressParser parser = new YtDlpProgressParser();

    @Test
    void parsesStructuredDownloadProgressLine() {
        String line = "YTD4J_PROG|downloading|5242880|10485760|NA|2621440.5|2";

        Optional<DownloadProgress> parsed = parser.parseProgress(line);

        assertThat(parsed).isPresent();
        DownloadProgress p = parsed.get();
        assertThat(p.percent()).isCloseTo(50.0, within(0.01));
        assertThat(p.downloadedBytes()).isEqualTo(5242880L);
        assertThat(p.totalBytes()).isEqualTo(10485760L);
        assertThat(p.speedBytesPerSec()).isCloseTo(2621440.5, within(0.01));
        assertThat(p.etaSeconds()).isEqualTo(2L);
        assertThat(p.postProcessing()).isFalse();
        assertThat(p.formattedSummary()).contains("50.0%", "5.0 MB / 10.0 MB", "ETA 0:02");
    }

    @Test
    void fallsBackToTotalBytesEstimateWhenExactTotalIsNa() {
        String line = "YTD4J_PROG|downloading|2500000|NA|10000000|NA|NA";

        DownloadProgress p = parser.parseProgress(line).orElseThrow();

        assertThat(p.percent()).isCloseTo(25.0, within(0.01));
        assertThat(p.totalBytes()).isEqualTo(10000000L);
        assertThat(p.speedBytesPerSec()).isNegative();
        assertThat(p.etaSeconds()).isNegative();
    }

    @Test
    void parsesPostProcessingLineAndFinalFilepath() {
        DownloadProgress post = parser.parseProgress("YTD4J_POST|started|Merger").orElseThrow();
        assertThat(post.postProcessing()).isTrue();
        assertThat(post.isIndeterminate()).isTrue();
        assertThat(post.stage()).contains("Merger");

        Optional<Path> file = parser.parseOutputFile("YTD4J_FILE|/downloads/Cool Video [abc].mp4");
        assertThat(file).contains(Path.of("/downloads/Cool Video [abc].mp4"));

        assertThat(parser.parseProgress("[youtube] Extracting URL: https://youtu.be/abc")).isEmpty();
        assertThat(parser.parseOutputFile("YTD4J_FILE|NA")).isEmpty();
    }
}
