package com.unnatxlabs.ytd4j.infrastructure.ytdlp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.unnatxlabs.ytd4j.domain.exception.MediaProbeException;
import com.unnatxlabs.ytd4j.domain.model.MediaItem;
import com.unnatxlabs.ytd4j.domain.model.MediaProbeResult;
import com.unnatxlabs.ytd4j.domain.model.PlaylistInfo;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class YtDlpJsonParserTest {

    private final YtDlpJsonParser parser = new YtDlpJsonParser(new ObjectMapper());

    @Test
    void parsesSingleVideoFixtureAndExcludesStoryboards() throws Exception {
        String json = readFixture("/fixtures/single_video.json");

        MediaProbeResult result = parser.parse(json, "https://fallback");

        assertThat(result).isInstanceOf(MediaProbeResult.SingleVideo.class);
        MediaItem item = ((MediaProbeResult.SingleVideo) result).item();

        assertThat(item.id()).isEqualTo("dQw4w9WgXcQ");
        assertThat(item.title()).isEqualTo("Clean Architecture in Java 21 — Full Walkthrough");
        assertThat(item.uploader()).isEqualTo("unnatx-labs");
        assertThat(item.formattedDuration()).isEqualTo("12:34");
        assertThat(item.viewCount()).isEqualTo(124560L);

        // Storyboard sb0 must be filtered out; 5 real streams remain (3 video + 2 audio)
        assertThat(item.formats()).hasSize(5);
        assertThat(item.videoFormats()).hasSize(3);
        assertThat(item.audioFormats()).hasSize(2);
        assertThat(item.availableHeights()).containsExactly(2160, 1080, 360);
        assertThat(item.videoFormats().getFirst().formatId()).isEqualTo("315");
        assertThat(item.audioFormats().getFirst().formatId()).isEqualTo("251");
    }

    @Test
    void parsesFlatPlaylistFixtureAndSkipsDeletedAndNullEntries() throws Exception {
        String json = readFixture("/fixtures/playlist_flat.json");

        MediaProbeResult result = parser.parse(json, "https://fallback");

        assertThat(result).isInstanceOf(MediaProbeResult.Playlist.class);
        PlaylistInfo playlist = ((MediaProbeResult.Playlist) result).playlist();

        assertThat(playlist.title()).isEqualTo("Java Desktop Mastery Series");
        assertThat(playlist.uploader()).isEqualTo("unnatx-labs");
        assertThat(playlist.count()).isEqualTo(3);

        assertThat(playlist.entries().get(0).index()).isEqualTo(1);
        assertThat(playlist.entries().get(1).index()).isEqualTo(2);
        assertThat(playlist.entries().get(1).url()).isEqualTo("https://www.youtube.com/watch?v=vid003");
        assertThat(playlist.entries().get(1).thumbnailUrl()).contains("vid003");
        assertThat(playlist.entries().get(2).formattedDuration()).isEqualTo("15:45");
    }

    @Test
    void throwsMediaProbeExceptionOnInvalidJson() {
        assertThatThrownBy(() -> parser.parse("{broken", "https://youtu.be/abc"))
                .isInstanceOf(MediaProbeException.class);
    }

    private String readFixture(String path) throws Exception {
        try (InputStream in = getClass().getResourceAsStream(path)) {
            assertThat(in).as("fixture %s", path).isNotNull();
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
