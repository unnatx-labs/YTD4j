package com.unnatxlabs.ytd4j.infrastructure.ytdlp;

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
}
