package com.unnatxlabs.ytd4j.infrastructure.process;

import com.unnatxlabs.ytd4j.infrastructure.config.OsPlatform;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessExecutorTest {

    private final ProcessExecutor executor = new ProcessExecutor();

    @AfterEach
    void tearDown() {
        executor.shutdownAll();
    }

    @Test
    void executesCommandAndStreamsOutputLines() {
        String javaBin = Path.of(System.getProperty("java.home"), "bin",
                OsPlatform.detect().executableName("java")).toString();
        List<String> streamedLines = Collections.synchronizedList(new ArrayList<>());

        ProcessResult result = executor.execute(
                ProcessRequest.builder(javaBin, "-version")
                        .timeout(Duration.ofSeconds(10))
                        .onStderrLine(streamedLines::add)
                        .build()
        );

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.exitCode()).isZero();
        assertThat(result.stderr()).isNotBlank();
        assertThat(streamedLines).isNotEmpty();
    }

    @Test
    void cancelsRunningProcessCleanly() throws Exception {
        List<String> sleepCmd = OsPlatform.detect().isWindows()
                ? List.of("powershell", "-NoProfile", "-Command", "Start-Sleep -Seconds 30")
                : List.of("sleep", "30");

        RunningProcess running = executor.start(ProcessRequest.builder(sleepCmd).build());
        assertThat(running.isAlive()).isTrue();

        running.cancel();
        ProcessResult result = running.completion().join();

        assertThat(result.cancelled()).isTrue();
        assertThat(result.isSuccess()).isFalse();
        assertThat(running.isAlive()).isFalse();
    }

    @Test
    void enforcesTimeoutAndTerminatesProcess() {
        List<String> sleepCmd = OsPlatform.detect().isWindows()
                ? List.of("powershell", "-NoProfile", "-Command", "Start-Sleep -Seconds 30")
                : List.of("sleep", "30");

        ProcessResult result = executor.execute(
                ProcessRequest.builder(sleepCmd)
                        .timeout(Duration.ofMillis(400))
                        .build()
        );

        assertThat(result.timedOut()).isTrue();
        assertThat(result.isSuccess()).isFalse();
    }
}
