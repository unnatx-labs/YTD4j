package com.unnatxlabs.ytd4j.domain.model;

/**
 * Download lifecycle state machine with explicit allowed transitions.
 */
public enum DownloadStatus {
    QUEUED("Queued"),
    DOWNLOADING("Downloading"),
    POST_PROCESSING("Post-Processing"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled");

    private final String displayLabel;

    DownloadStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String displayLabel() {
        return displayLabel;
    }

    public boolean isActive() {
        return this == DOWNLOADING || this == POST_PROCESSING;
    }

    public boolean isFinished() {
        return this == COMPLETED || this == FAILED || this == CANCELLED;
    }

    public boolean canTransitionTo(DownloadStatus next) {
        if (next == null || next == this) {
            return next == this;
        }
        return switch (this) {
            case QUEUED -> next == DOWNLOADING || next == CANCELLED || next == FAILED;
            case DOWNLOADING -> next == POST_PROCESSING || next == COMPLETED || next == FAILED || next == CANCELLED;
            case POST_PROCESSING -> next == COMPLETED || next == FAILED || next == CANCELLED;
            case COMPLETED -> false;
            case FAILED, CANCELLED -> next == QUEUED;
        };
    }
}
