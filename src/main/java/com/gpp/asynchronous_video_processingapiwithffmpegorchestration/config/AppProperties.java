package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.nio.file.Path;
import java.nio.file.Paths;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private boolean workerEnabled = false;

    @NotBlank
    private String queueName = "video-processing-jobs";

    @NotBlank
    private String uploadDir = "uploads";

    @NotBlank
    private String processedMediaDir = "processed_media";

    @Min(1)
    private long queuePollTimeoutSeconds = 5;

    @Min(30)
    private long ffmpegTimeoutSeconds = 600;

    public Path getUploadDirPath() {
        return Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public Path getProcessedMediaDirPath() {
        return Paths.get(processedMediaDir).toAbsolutePath().normalize();
    }
}
