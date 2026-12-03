package com.unnatxlabs.ytd4j.infrastructure.ytdlp;

import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.AppTheme;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.BinaryInfo;
import com.unnatxlabs.ytd4j.domain.model.BinarySource;
import com.unnatxlabs.ytd4j.domain.model.BinaryTool;
import com.unnatxlabs.ytd4j.domain.model.DownloadSelection;
import com.unnatxlabs.ytd4j.domain.model.QualityPreset;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class YtDlpCommandBuilderTest {

    @Test
    void buildsSafeProbeCommandWithFlatPlaylist() {
        Path ytDlp = Path.of("/bin/yt-dlp");
        List<String> cmd = YtDlpCommandBuilder.buildProbeCommand(
                ytDlp,
                "https://www.youtube.com/playlist?list=PL123",
                false
        );

        assertThat(cmd).containsSequence(ytDlp.toString(), "--no-warnings", "--encoding", "utf-8");
        assertThat(cmd).contains("--dump-single-json", "--skip-download", "--flat-playlist");
        assertThat(cmd).doesNotContain("--no-playlist");
        assertThat(cmd.subList(cmd.size() - 2, cmd.size()))
                .containsExactly("--", "https://www.youtube.com/playlist?list=PL123");
    }

    @Test
    void buildsProbeCommandWithNoPlaylistWhenIgnoringPlaylist() {
        List<String> cmd = YtDlpCommandBuilder.buildProbeCommand(
                Path.of("yt-dlp.exe"),
                "https://www.youtube.com/watch?v=abc&list=PL123",
                true
        );

        assertThat(cmd).contains("--no-playlist");
        assertThat(cmd).doesNotContain("--flat-playlist");
    }

    @Test
    void buildsDownloadCommandWithFfmpegAndAudioExtraction() {
        List<String> cmd = YtDlpCommandBuilder.create(Path.of("/bin/yt-dlp"))
                .ffmpegLocation(Path.of("/bin/ffmpeg"))
                .format("bestaudio/best")
                .extractAudio("mp3")
                .outputTemplate(Path.of("/downloads"), "%(title)s.%(ext)s")
                .embedMetadata(true)
                .embedThumbnail(true)
                .url("https://youtu.be/abc")
                .build();

        assertThat(cmd).contains("-f", "bestaudio/best", "-x", "--audio-format", "mp3",
                "--embed-metadata", "--embed-thumbnail", "--", "https://youtu.be/abc");
    }

    @Test
    void buildDownloadCommandIncludesSubtitlesRateLimitAndProgressFlagsForVideo() {
        BinariesStatus binaries = new BinariesStatus(
                new BinaryInfo(BinaryTool.YT_DLP, BinarySource.MANAGED, Path.of("/bin/yt-dlp"), "2026.11"),
                new BinaryInfo(BinaryTool.FFMPEG, BinarySource.MANAGED, Path.of("/bin/ffmpeg"), "7.1")
        );
        AppSettings settings = new AppSettings(
                "/downloads", AppTheme.DARK, 2, "%(title)s.%(ext)s",
                true, true, "", "", true, "en.*,es.*", "4.5M"
        );
        DownloadSelection selection = new DownloadSelection(
                "Sample Video", "https://youtu.be/abc", "",
                QualityPreset.FHD_1080P, "", "mp4", Path.of("/downloads")
        );

        List<String> cmd = YtDlpCommandBuilder.buildDownloadCommand(selection, settings, binaries);

        assertThat(cmd).contains(
                "--no-playlist",
                "--no-simulate",
                "--progress-template", YtDlpProgressParser.DOWNLOAD_TEMPLATE,
                "--progress-template", YtDlpProgressParser.POSTPROCESS_TEMPLATE,
                "--limit-rate", "4.5M",
                "--write-subs", "--write-auto-subs", "--sub-langs", "en.*,es.*", "--embed-subs",
                "--merge-output-format", "mp4",
                "--", "https://youtu.be/abc"
        );
    }

    @Test
    void buildDownloadCommandOmitsSubtitlesForAudioOnlyPreset() {
        BinariesStatus binaries = new BinariesStatus(
                new BinaryInfo(BinaryTool.YT_DLP, BinarySource.MANAGED, Path.of("/bin/yt-dlp"), "2026.11"),
                new BinaryInfo(BinaryTool.FFMPEG, BinarySource.MANAGED, Path.of("/bin/ffmpeg"), "7.1")
        );
        AppSettings settings = new AppSettings(
                "/downloads", AppTheme.DARK, 2, "%(title)s.%(ext)s",
                true, true, "", "", true, "en.*", ""
        );
        DownloadSelection selection = new DownloadSelection(
                "Sample Audio", "https://youtu.be/audio", "",
                QualityPreset.AUDIO_MP3, "", "mp3", Path.of("/downloads")
        );

        List<String> cmd = YtDlpCommandBuilder.buildDownloadCommand(selection, settings, binaries);

        assertThat(cmd).contains("-x", "--audio-format", "mp3");
        assertThat(cmd).doesNotContain("--write-subs", "--embed-subs", "--limit-rate");
    }
}
