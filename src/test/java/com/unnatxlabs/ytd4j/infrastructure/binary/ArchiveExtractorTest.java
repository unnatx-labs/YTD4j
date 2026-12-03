package com.unnatxlabs.ytd4j.infrastructure.binary;

import com.unnatxlabs.ytd4j.infrastructure.process.ProcessExecutor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;

class ArchiveExtractorTest {

    private final ProcessExecutor processExecutor = new ProcessExecutor();
    private final ArchiveExtractor extractor = new ArchiveExtractor(processExecutor);

    @AfterEach
    void tearDown() {
        processExecutor.shutdownAll();
    }

    @Test
    void extractsNestedBinariesAndIgnoresZipSlipEntries(@TempDir Path tempDir) throws Exception {
        Path zipPath = tempDir.resolve("ffmpeg-bundle.zip");
        try (OutputStream fos = Files.newOutputStream(zipPath);
             ZipOutputStream zos = new ZipOutputStream(fos)) {
            addEntry(zos, "ffmpeg-master/bin/ffmpeg.exe", "fake-ffmpeg-binary");
            addEntry(zos, "ffmpeg-master/bin/ffprobe.exe", "fake-ffprobe-binary");
            addEntry(zos, "ffmpeg-master/README.txt", "readme");
            addEntry(zos, "../../evil/ffmpeg.exe", "malicious-payload");
        }

        Path binDir = tempDir.resolve("bin");
        Map<String, Path> extracted = extractor.extractBinariesFromZip(
                zipPath, binDir, Set.of("ffmpeg.exe", "ffprobe.exe")
        );

        assertThat(extracted).containsOnlyKeys("ffmpeg.exe", "ffprobe.exe");
        assertThat(Files.readString(extracted.get("ffmpeg.exe"))).isEqualTo("fake-ffmpeg-binary");
        assertThat(Files.readString(extracted.get("ffprobe.exe"))).isEqualTo("fake-ffprobe-binary");
        assertThat(Files.exists(binDir.resolve("README.txt"))).isFalse();
    }

    private static void addEntry(ZipOutputStream zos, String name, String content) throws Exception {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }
}
