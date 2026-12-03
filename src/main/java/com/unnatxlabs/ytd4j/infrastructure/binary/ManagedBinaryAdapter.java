package com.unnatxlabs.ytd4j.infrastructure.binary;

import com.unnatxlabs.ytd4j.application.port.out.BinaryManagerPort;
import com.unnatxlabs.ytd4j.domain.exception.BinaryManagementException;
import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.BinaryDownloadProgress;
import com.unnatxlabs.ytd4j.domain.model.BinaryInfo;
import com.unnatxlabs.ytd4j.domain.model.BinarySource;
import com.unnatxlabs.ytd4j.domain.model.BinaryTool;
import com.unnatxlabs.ytd4j.infrastructure.config.AppPaths;
import com.unnatxlabs.ytd4j.infrastructure.config.OsPlatform;
import com.unnatxlabs.ytd4j.infrastructure.process.ProcessExecutor;
import com.unnatxlabs.ytd4j.infrastructure.process.ProcessRequest;
import com.unnatxlabs.ytd4j.infrastructure.process.ProcessResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Duration;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resolves, verifies, downloads, and updates managed yt-dlp and ffmpeg binaries across Windows, macOS, and Linux.
 */
@Component
public final class ManagedBinaryAdapter implements BinaryManagerPort {

    private static final Logger log = LoggerFactory.getLogger(ManagedBinaryAdapter.class);
    private static final Pattern FFMPEG_VERSION_PATTERN = Pattern.compile("ffmpeg version\\s+([^\\s]+)");

    private final OsPlatform platform;
    private final AppPaths appPaths;
    private final ProcessExecutor processExecutor;
    private final HttpBinaryDownloader downloader;
    private final ArchiveExtractor archiveExtractor;
    private final BinaryDownloadStrategy downloadStrategy;

    public ManagedBinaryAdapter(
            OsPlatform platform,
            AppPaths appPaths,
            ProcessExecutor processExecutor,
            HttpBinaryDownloader downloader,
            ArchiveExtractor archiveExtractor,
            List<BinaryDownloadStrategy> strategies
    ) {
        this.platform = Objects.requireNonNull(platform, "platform must not be null");
        this.appPaths = Objects.requireNonNull(appPaths, "appPaths must not be null");
        this.processExecutor = Objects.requireNonNull(processExecutor, "processExecutor must not be null");
        this.downloader = Objects.requireNonNull(downloader, "downloader must not be null");
        this.archiveExtractor = Objects.requireNonNull(archiveExtractor, "archiveExtractor must not be null");
        this.downloadStrategy = strategies.stream()
                .filter(s -> s.supports(platform))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No BinaryDownloadStrategy found for " + platform));
    }

    @Override
    public BinariesStatus inspect(AppSettings settings) {
        Objects.requireNonNull(settings, "settings must not be null");
        BinaryInfo ytDlp = inspectTool(BinaryTool.YT_DLP, settings.customYtDlpPath());
        BinaryInfo ffmpeg = inspectTool(BinaryTool.FFMPEG, settings.customFfmpegPath());
        return new BinariesStatus(ytDlp, ffmpeg);
    }

    @Override
    public BinaryInfo installOrUpdate(BinaryTool tool, Consumer<BinaryDownloadProgress> progressCallback) {
        Objects.requireNonNull(tool, "tool must not be null");
        Consumer<BinaryDownloadProgress> callback = (progressCallback != null) ? progressCallback : p -> {};

        String arch = OsPlatform.detectArch();
        return switch (tool) {
            case YT_DLP -> installYtDlp(arch, callback);
            case FFMPEG -> installFfmpeg(arch, callback);
        };
    }

    private BinaryInfo installYtDlp(String arch, Consumer<BinaryDownloadProgress> callback) {
        URI uri = downloadStrategy.ytDlpDownloadUri(arch);
        Path target = managedBinaryPath(BinaryTool.YT_DLP);
        downloader.download(BinaryTool.YT_DLP, uri, target, callback);
        ensureExecutable(target);

        callback.accept(new BinaryDownloadProgress(BinaryTool.YT_DLP, 100, 100, "Verifying yt-dlp..."));
        String version = detectVersion(BinaryTool.YT_DLP, target);
        if (version.isBlank()) {
            throw new BinaryManagementException("Downloaded yt-dlp failed verification at " + target);
        }
        return new BinaryInfo(BinaryTool.YT_DLP, BinarySource.MANAGED, target, version);
    }

    private BinaryInfo installFfmpeg(String arch, Consumer<BinaryDownloadProgress> callback) {
        URI uri = downloadStrategy.ffmpegDownloadUri(arch);
        BinaryDownloadStrategy.ArchiveFormat format = downloadStrategy.ffmpegArchiveFormat();
        String ffmpegName = platform.executableName("ffmpeg");
        String ffprobeName = platform.executableName("ffprobe");

        Path archiveFile = appPaths.binDir().resolve(
                format == BinaryDownloadStrategy.ArchiveFormat.TAR_XZ ? "ffmpeg-download.tar.xz" : "ffmpeg-download.zip"
        );
        try {
            downloader.download(BinaryTool.FFMPEG, uri, archiveFile, callback);
            callback.accept(new BinaryDownloadProgress(BinaryTool.FFMPEG, 0, -1, "Extracting ffmpeg..."));

            Set<String> wanted = Set.of(ffmpegName, ffprobeName);
            Map<String, Path> extracted = switch (format) {
                case ZIP -> archiveExtractor.extractBinariesFromZip(archiveFile, appPaths.binDir(), wanted);
                case TAR_XZ -> archiveExtractor.extractBinariesFromTarXz(archiveFile, appPaths.binDir(), wanted);
                case RAW -> Map.of(ffmpegName, archiveFile);
            };

            Path ffmpegPath = extracted.get(ffmpegName);
            if (ffmpegPath == null || !Files.exists(ffmpegPath)) {
                throw new BinaryManagementException("Archive did not contain expected executable: " + ffmpegName);
            }
            ensureExecutable(ffmpegPath);
            Path ffprobePath = extracted.get(ffprobeName);
            if (ffprobePath != null && Files.exists(ffprobePath)) {
                ensureExecutable(ffprobePath);
            }

            callback.accept(new BinaryDownloadProgress(BinaryTool.FFMPEG, 100, 100, "Verifying ffmpeg..."));
            String version = detectVersion(BinaryTool.FFMPEG, ffmpegPath);
            if (version.isBlank()) {
                throw new BinaryManagementException("Extracted ffmpeg failed verification at " + ffmpegPath);
            }
            return new BinaryInfo(BinaryTool.FFMPEG, BinarySource.MANAGED, ffmpegPath, version);
        } finally {
            try {
                Files.deleteIfExists(archiveFile);
            } catch (IOException ignored) {
            }
        }
    }

    private BinaryInfo inspectTool(BinaryTool tool, String customPath) {
        // 1. User-configured custom binary path
        if (customPath != null && !customPath.isBlank()) {
            Path custom = Path.of(customPath);
            if (isUsableFile(custom)) {
                String version = detectVersion(tool, custom);
                if (!version.isBlank()) {
                    return new BinaryInfo(tool, BinarySource.CUSTOM, custom, version);
                }
            }
        }

        // 2. Managed binary under AppPaths.binDir()
        Path managed = managedBinaryPath(tool);
        if (isUsableFile(managed)) {
            String version = detectVersion(tool, managed);
            if (!version.isBlank()) {
                return new BinaryInfo(tool, BinarySource.MANAGED, managed, version);
            }
        }

        // 3. System PATH lookup
        Optional<Path> systemBinary = findOnSystemPath(platform.executableName(tool.executableBaseName()));
        if (systemBinary.isPresent()) {
            Path path = systemBinary.get();
            String version = detectVersion(tool, path);
            if (!version.isBlank()) {
                return new BinaryInfo(tool, BinarySource.SYSTEM_PATH, path, version);
            }
        }

        return BinaryInfo.missing(tool);
    }

    private Path managedBinaryPath(BinaryTool tool) {
        return appPaths.binDir().resolve(platform.executableName(tool.executableBaseName()));
    }

    private String detectVersion(BinaryTool tool, Path executable) {
        List<String> cmd = switch (tool) {
            case YT_DLP -> List.of(executable.toString(), "--version");
            case FFMPEG -> List.of(executable.toString(), "-version");
        };
        try {
            ProcessResult result = processExecutor.execute(
                    ProcessRequest.builder(cmd).timeout(Duration.ofSeconds(10)).build()
            );
            if (!result.isSuccess()) {
                return "";
            }
            return parseVersion(tool, result.stdout());
        } catch (Exception ex) {
            log.debug("Version probe failed for {} at {}: {}", tool, executable, ex.getMessage());
            return "";
        }
    }

    static String parseVersion(BinaryTool tool, String stdout) {
        if (stdout == null || stdout.isBlank()) {
            return "";
        }
        String firstLine = stdout.lines().findFirst().orElse("").trim();
        if (tool == BinaryTool.YT_DLP) {
            return firstLine;
        }
        Matcher matcher = FFMPEG_VERSION_PATTERN.matcher(firstLine);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return firstLine;
    }

    private Optional<Path> findOnSystemPath(String executableName) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null || pathEnv.isBlank()) {
            return Optional.empty();
        }
        for (String entry : pathEnv.split(Pattern.quote(File.pathSeparator))) {
            if (entry.isBlank()) {
                continue;
            }
            try {
                Path candidate = Path.of(entry.trim()).resolve(executableName);
                if (isUsableFile(candidate)) {
                    return Optional.of(candidate);
                }
            } catch (Exception ignored) {
            }
        }
        return Optional.empty();
    }

    private static boolean isUsableFile(Path path) {
        return path != null && Files.isRegularFile(path) && Files.isReadable(path);
    }

    private void ensureExecutable(Path path) {
        if (platform.isWindows()) {
            return;
        }
        try {
            Set<PosixFilePermission> perms = EnumSet.of(
                    PosixFilePermission.OWNER_READ,
                    PosixFilePermission.OWNER_WRITE,
                    PosixFilePermission.OWNER_EXECUTE,
                    PosixFilePermission.GROUP_READ,
                    PosixFilePermission.GROUP_EXECUTE,
                    PosixFilePermission.OTHERS_READ,
                    PosixFilePermission.OTHERS_EXECUTE
            );
            Files.setPosixFilePermissions(path, perms);
        } catch (UnsupportedOperationException | IOException ex) {
            boolean ok = path.toFile().setExecutable(true, false);
            if (!ok) {
                log.warn("Unable to mark {} as executable", path, ex);
            }
        }
    }
}
