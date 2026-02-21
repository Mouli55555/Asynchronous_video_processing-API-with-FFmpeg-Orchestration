package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.dto;

import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.domain.ProcessingJob;

public record UploadVideoResponse(
        String jobId,
        String status,
        String originalFilename
) {
    public static UploadVideoResponse from(ProcessingJob job) {
        return new UploadVideoResponse(
                job.getId().toString(),
                job.getStatus().toApiValue(),
                job.getOriginalFilename()
        );
    }
}
