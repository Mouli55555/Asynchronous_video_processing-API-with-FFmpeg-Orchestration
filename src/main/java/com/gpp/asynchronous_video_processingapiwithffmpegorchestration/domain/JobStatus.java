package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.domain;

import java.util.Locale;

public enum JobStatus {
    PENDING,
    PROCESSING,
    COMPLETED,
    FAILED,
    PARTIAL_FAILURE;

    public String toApiValue() {
        return name().toLowerCase(Locale.ROOT);
    }
}
