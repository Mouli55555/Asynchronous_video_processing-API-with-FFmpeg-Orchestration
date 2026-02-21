package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.worker;

public record ProcessingStepResult(
        String stepName,
        boolean success,
        int exitCode,
        boolean timedOut,
        String stdout,
        String stderr
) {
}
