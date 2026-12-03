package com.unnatxlabs.ytd4j.infrastructure.binary;

import com.unnatxlabs.ytd4j.domain.exception.BinaryManagementException;
import com.unnatxlabs.ytd4j.infrastructure.process.ProcessExecutor;
import com.unnatxlabs.ytd4j.infrastructure.process.ProcessRequest;
import com.unnatxlabs.ytd4j.infrastructure.process.ProcessResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Safely extracts target executable files from ZIP or TAR.XZ archives with Zip-Slip protection.
 */
@Component
public final class ArchiveExtractor {

    private static final Logger log = LoggerFactory.getLogger(ArchiveExtractor.class);

    private final ProcessExecutor processExecutor;

    public ArchiveExtractor(ProcessExecutor processExecutor) {
        this.processExecutor = Objects.requireNonNull(processExecutor, "processExecutor must not be null");
    }

    /**
     * Extracts matching filenames (case-insensitive) from a ZIP archive directly into targetDir.
     */
    public Map<String, Path> extractBinariesFromZip(Path zipFile, Path targetDir, Set<String> targetFilenames) {
        Objects.requireNonNull(zipFile, "zipFile must not be null");
        Objects.requireNonNull(targetDir, "targetDir must not be null");
        Objects.requireNonNull(targetFilenames, "targetFilenames must not be null");

        Map<String, Path> extracted = new HashMap<>();
        Path normalizedTargetDir = targetDir.toAbsolutePath().normalize();

        try {
            Files.createDirectories(normalizedTargetDir);
            try (InputStream fis = Files.newInputStream(zipFile);
                 ZipInputStream zis = new ZipInputStream(fis)) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    if (entry.isDirectory()) {
                        zis.closeEntry();
                        continue;
                    }
                    String entryName = entry.getName().replace('\\', '/');
                    if (entryName.contains("..")) {
                        log.warn("Skipping suspicious archive entry: {}", entryName);
                        zis.closeEntry();
                        continue;
                    }
                    String fileName = entryName.contains("/")
                            ? entryName.substring(entryName.lastIndexOf('/') + 1)
                            : entryName;

                    String matchedTarget = findMatchingTarget(fileName, targetFilenames);
                    if (matchedTarget != null) {
                        Path destination = normalizedTargetDir.resolve(matchedTarget).normalize();
                        if (!destination.startsWith(normalizedTargetDir)) {
                            throw new BinaryManagementException("Blocked zip-slip extraction attempt: " + entryName);
                        }
                        Path tempFile = normalizedTargetDir.resolve(matchedTarget + ".part");
                        Files.copy(zis, tempFile, StandardCopyOption.REPLACE_EXISTING);
                        Files.move(tempFile, destination, StandardCopyOption.REPLACE_EXISTING);
                        extracted.put(matchedTarget, destination);
                        log.debug("Extracted {} -> {}", entryName, destination);
                    }
                    zis.closeEntry();
                }
            }
        } catch (IOException ex) {
            throw new BinaryManagementException("Failed to extract binaries from ZIP archive " + zipFile, ex);
        }

        return extracted;
    }

    /**
     * Extracts matching filenames from a .tar.xz archive using system tar (Linux).
     */
    public Map<String, Path> extractBinariesFromTarXz(Path tarXzFile, Path targetDir, Set<String> targetFilenames) {
        Objects.requireNonNull(tarXzFile, "tarXzFile must not be null");
        Objects.requireNonNull(targetDir, "targetDir must not be null");
        Objects.requireNonNull(targetFilenames, "targetFilenames must not be null");

        Path tempExtractDir = null;
        try {
            Files.createDirectories(targetDir);
            tempExtractDir = Files.createTempDirectory("ytd4j-extract-");

            ProcessResult result = processExecutor.execute(
                    ProcessRequest.builder("tar", "-xJf", tarXzFile.toString(), "-C", tempExtractDir.toString())
                            .timeout(Duration.ofMinutes(3))
                            .build()
            );
            if (!result.isSuccess()) {
                throw new BinaryManagementException(
                        "Failed to extract tar.xz archive (exit " + result.exitCode() + "): " + result.stderr()
                );
            }

            Map<String, Path> extracted = new HashMap<>();
            try (Stream<Path> files = Files.walk(tempExtractDir)) {
                for (Path file : files.filter(Files::isRegularFile).toList()) {
                    String name = file.getFileName().toString();
                    String matched = findMatchingTarget(name, targetFilenames);
                    if (matched != null) {
                        Path destination = targetDir.resolve(matched);
                        Files.copy(file, destination, StandardCopyOption.REPLACE_EXISTING);
                        extracted.put(matched, destination);
                    }
                }
            }
            return extracted;
        } catch (IOException ex) {
            throw new BinaryManagementException("Failed to extract tar.xz archive " + tarXzFile, ex);
        } finally {
            deleteQuietly(tempExtractDir);
        }
    }

    private static String findMatchingTarget(String candidate, Set<String> targets) {
        for (String target : targets) {
            if (target.equalsIgnoreCase(candidate)) {
                return target;
            }
        }
        return null;
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }
}
