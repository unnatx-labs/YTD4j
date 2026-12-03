package com.unnatxlabs.ytd4j.infrastructure.ytdlp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unnatxlabs.ytd4j.domain.exception.MediaProbeException;
import com.unnatxlabs.ytd4j.domain.model.MediaItem;
import com.unnatxlabs.ytd4j.domain.model.MediaProbeResult;
import com.unnatxlabs.ytd4j.domain.model.PlaylistEntry;
import com.unnatxlabs.ytd4j.domain.model.PlaylistInfo;
import com.unnatxlabs.ytd4j.domain.model.VideoFormat;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Parses yt-dlp --dump-single-json output into domain MediaProbeResult models.
 */
@Component
public final class YtDlpJsonParser {

    private final ObjectMapper objectMapper;

    public YtDlpJsonParser(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper must not be null");
    }

    public MediaProbeResult parse(String json, String fallbackUrl) {
        if (json == null || json.isBlank()) {
            throw new MediaProbeException("yt-dlp returned empty metadata output.");
        }
        try {
            JsonNode root = objectMapper.readTree(json);
            if (root == null || !root.isObject()) {
                throw new MediaProbeException("Unexpected JSON payload returned by yt-dlp.");
            }

            String type = textOrEmpty(root, "_type");
            if ("playlist".equalsIgnoreCase(type) || (root.has("entries") && root.get("entries").isArray())) {
                return new MediaProbeResult.Playlist(parsePlaylist(root, fallbackUrl));
            }
            return new MediaProbeResult.SingleVideo(parseVideo(root, fallbackUrl));
        } catch (IOException ex) {
            throw new MediaProbeException("Unable to parse metadata JSON from yt-dlp.", ex);
        }
    }

    private MediaItem parseVideo(JsonNode root, String fallbackUrl) {
        String id = textOrEmpty(root, "id");
        String title = textOrEmpty(root, "title");
        String uploader = firstNonBlank(
                textOrEmpty(root, "uploader"),
                textOrEmpty(root, "channel"),
                textOrEmpty(root, "creator")
        );
        String webpageUrl = firstNonBlank(textOrEmpty(root, "webpage_url"), fallbackUrl);
        String thumbnailUrl = extractBestThumbnail(root);
        long duration = longOrDefault(root, "duration", -1L);
        long viewCount = longOrDefault(root, "view_count", -1L);
        boolean isLive = root.path("is_live").asBoolean(false);

        List<VideoFormat> formats = parseFormats(root.get("formats"));
        return new MediaItem(id, title, uploader, webpageUrl, thumbnailUrl, duration, viewCount, isLive, formats);
    }

    private PlaylistInfo parsePlaylist(JsonNode root, String fallbackUrl) {
        String id = textOrEmpty(root, "id");
        String title = textOrEmpty(root, "title");
        String uploader = firstNonBlank(
                textOrEmpty(root, "uploader"),
                textOrEmpty(root, "channel"),
                textOrEmpty(root, "playlist_uploader")
        );
        String webpageUrl = firstNonBlank(textOrEmpty(root, "webpage_url"), fallbackUrl);

        List<PlaylistEntry> entries = new ArrayList<>();
        JsonNode entriesNode = root.get("entries");
        if (entriesNode != null && entriesNode.isArray()) {
            int idx = 1;
            for (JsonNode entryNode : entriesNode) {
                if (entryNode == null || entryNode.isNull() || !entryNode.isObject()) {
                    continue;
                }
                String entryId = textOrEmpty(entryNode, "id");
                String entryTitle = textOrEmpty(entryNode, "title");
                // Skip deleted/private placeholders that have no playable URL or ID
                if ("[Deleted video]".equalsIgnoreCase(entryTitle) || "[Private video]".equalsIgnoreCase(entryTitle)) {
                    continue;
                }
                String entryUrl = resolveEntryUrl(entryNode, entryId);
                if (entryUrl.isBlank()) {
                    continue;
                }
                String entryUploader = firstNonBlank(
                        textOrEmpty(entryNode, "uploader"),
                        textOrEmpty(entryNode, "channel"),
                        uploader
                );
                long duration = longOrDefault(entryNode, "duration", -1L);
                String thumb = extractBestThumbnail(entryNode);
                entries.add(new PlaylistEntry(idx++, entryId, entryTitle, entryUrl, entryUploader, duration, thumb));
            }
        }

        if (entries.isEmpty()) {
            throw new MediaProbeException("Playlist contains no available downloadable videos.");
        }

        return new PlaylistInfo(id, title, uploader, webpageUrl, entries);
    }

    private List<VideoFormat> parseFormats(JsonNode formatsNode) {
        if (formatsNode == null || !formatsNode.isArray()) {
            return List.of();
        }
        List<VideoFormat> result = new ArrayList<>();
        for (JsonNode node : formatsNode) {
            if (node == null || !node.isObject()) {
                continue;
            }
            String formatId = textOrEmpty(node, "format_id");
            if (formatId.isBlank()) {
                continue;
            }
            String vcodec = textOrEmpty(node, "vcodec");
            String acodec = textOrEmpty(node, "acodec");
            // Ignore storyboard/mhtml thumbnail sheets that have neither video nor audio
            if (isCodecNone(vcodec) && isCodecNone(acodec)) {
                continue;
            }
            String ext = textOrEmpty(node, "ext");
            int width = node.path("width").asInt(0);
            int height = node.path("height").asInt(0);
            double fps = node.path("fps").asDouble(0.0);
            long filesize = longOrDefault(node, "filesize", -1L);
            if (filesize <= 0) {
                filesize = longOrDefault(node, "filesize_approx", -1L);
            }
            double tbr = node.path("tbr").asDouble(0.0);
            if (tbr <= 0) {
                tbr = node.path("abr").asDouble(0.0);
            }
            String note = textOrEmpty(node, "format_note");

            result.add(new VideoFormat(formatId, ext, width, height, fps, vcodec, acodec, filesize, tbr, note));
        }
        return result;
    }

    private static String resolveEntryUrl(JsonNode entryNode, String entryId) {
        String direct = firstNonBlank(
                textOrEmpty(entryNode, "webpage_url"),
                textOrEmpty(entryNode, "url")
        );
        if (direct.startsWith("http://") || direct.startsWith("https://")) {
            return direct;
        }
        if (!entryId.isBlank()) {
            return "https://www.youtube.com/watch?v=" + entryId;
        }
        return direct;
    }

    private static String extractBestThumbnail(JsonNode node) {
        String direct = textOrEmpty(node, "thumbnail");
        if (!direct.isBlank()) {
            return direct;
        }
        JsonNode thumbs = node.get("thumbnails");
        if (thumbs != null && thumbs.isArray() && !thumbs.isEmpty()) {
            JsonNode last = thumbs.get(thumbs.size() - 1);
            return textOrEmpty(last, "url");
        }
        return "";
    }

    private static boolean isCodecNone(String codec) {
        return codec == null || codec.isBlank() || "none".equalsIgnoreCase(codec.trim());
    }

    private static String textOrEmpty(JsonNode node, String field) {
        JsonNode child = node.get(field);
        return (child == null || child.isNull()) ? "" : child.asText("").trim();
    }

    private static long longOrDefault(JsonNode node, String field, long fallback) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull() || !child.isNumber()) {
            return fallback;
        }
        return Math.round(child.asDouble(fallback));
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return "";
    }
}
