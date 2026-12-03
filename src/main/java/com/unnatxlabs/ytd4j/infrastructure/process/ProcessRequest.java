package com.unnatxlabs.ytd4j.infrastructure.process;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Immutable specification for executing an external CLI process.
 */
public final class ProcessRequest {

    private final List<String> command;
    private final Path workingDirectory;
    private final Map<String, String> environment;
    private final Duration timeout;
    private final Consumer<String> stdoutConsumer;
    private final Consumer<String> stderrConsumer;
    private final boolean captureOutput;

    private ProcessRequest(Builder builder) {
        if (builder.command.isEmpty()) {
            throw new IllegalArgumentException("command must not be empty");
        }
        this.command = List.copyOf(builder.command);
        this.workingDirectory = builder.workingDirectory;
        this.environment = Collections.unmodifiableMap(new LinkedHashMap<>(builder.environment));
        this.timeout = builder.timeout;
        this.stdoutConsumer = builder.stdoutConsumer;
        this.stderrConsumer = builder.stderrConsumer;
        this.captureOutput = builder.captureOutput;
    }

    public static Builder builder(List<String> command) {
        return new Builder(command);
    }

    public static Builder builder(String... command) {
        return new Builder(List.of(command));
    }

    public List<String> command() {
        return command;
    }

    public Path workingDirectory() {
        return workingDirectory;
    }

    public Map<String, String> environment() {
        return environment;
    }

    public Duration timeout() {
        return timeout;
    }

    public Consumer<String> stdoutConsumer() {
        return stdoutConsumer;
    }

    public Consumer<String> stderrConsumer() {
        return stderrConsumer;
    }

    public boolean captureOutput() {
        return captureOutput;
    }

    public static final class Builder {
        private final List<String> command = new ArrayList<>();
        private Path workingDirectory;
        private final Map<String, String> environment = new LinkedHashMap<>();
        private Duration timeout;
        private Consumer<String> stdoutConsumer = line -> {};
        private Consumer<String> stderrConsumer = line -> {};
        private boolean captureOutput = true;

        private Builder(List<String> command) {
            Objects.requireNonNull(command, "command must not be null");
            this.command.addAll(command);
        }

        public Builder workingDirectory(Path workingDirectory) {
            this.workingDirectory = workingDirectory;
            return this;
        }

        public Builder env(String key, String value) {
            this.environment.put(Objects.requireNonNull(key), Objects.requireNonNull(value));
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public Builder onStdoutLine(Consumer<String> consumer) {
            this.stdoutConsumer = Objects.requireNonNull(consumer, "stdoutConsumer must not be null");
            return this;
        }

        public Builder onStderrLine(Consumer<String> consumer) {
            this.stderrConsumer = Objects.requireNonNull(consumer, "stderrConsumer must not be null");
            return this;
        }

        public Builder captureOutput(boolean captureOutput) {
            this.captureOutput = captureOutput;
            return this;
        }

        public ProcessRequest build() {
            return new ProcessRequest(this);
        }
    }
}
