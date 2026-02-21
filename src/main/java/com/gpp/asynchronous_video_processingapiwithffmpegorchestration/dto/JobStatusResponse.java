package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record JobStatusResponse(
        String jobId,
        String status,
        String originalFilename,
        Map<String, String> processedFiles
) {
}
