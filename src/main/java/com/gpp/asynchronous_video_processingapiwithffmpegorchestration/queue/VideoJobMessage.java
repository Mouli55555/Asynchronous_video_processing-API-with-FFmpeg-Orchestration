package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.queue;

import java.util.UUID;

public record VideoJobMessage(
        UUID jobId,
        String inputPath,
        String originalFilename
) {
}
