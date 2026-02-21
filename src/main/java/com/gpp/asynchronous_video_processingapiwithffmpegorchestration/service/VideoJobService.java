package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.service;

import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.config.AppProperties;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.domain.JobStatus;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.domain.ProcessingJob;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.dto.JobStatusResponse;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.dto.UploadVideoResponse;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.exception.JobNotFoundException;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.queue.VideoJobMessage;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.queue.VideoJobQueuePublisher;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.repository.ProcessingJobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VideoJobService {

    private final AppProperties appProperties;
    private final ProcessingJobRepository processingJobRepository;
    private final VideoJobQueuePublisher queuePublisher;

    @Transactional
    public UploadVideoResponse enqueueVideoProcessing(MultipartFile videoFile) {
        if (videoFile == null || videoFile.isEmpty()) {
            throw new IllegalArgumentException("A non-empty 'video' file is required");
        }

        String originalFilename = sanitizeFilename(videoFile.getOriginalFilename());
        UUID jobId = UUID.randomUUID();
        Path jobUploadDirectory = appProperties.getUploadDirPath().resolve(jobId.toString()).normalize();

        try {
            Files.createDirectories(jobUploadDirectory);
            Path storedVideoPath = jobUploadDirectory.resolve(originalFilename).normalize();
            if (!storedVideoPath.startsWith(jobUploadDirectory)) {
                throw new IllegalArgumentException("Invalid file name");
            }

            try (InputStream inputStream = videoFile.getInputStream()) {
                Files.copy(inputStream, storedVideoPath, StandardCopyOption.REPLACE_EXISTING);
            }

            ProcessingJob job = ProcessingJob.builder()
                    .id(jobId)
                    .originalFilename(originalFilename)
                    .status(JobStatus.PENDING)
                    .createdAt(Instant.now())
                    .build();
            processingJobRepository.save(job);

            queuePublisher.publish(new VideoJobMessage(jobId, storedVideoPath.toString(), originalFilename));
            return UploadVideoResponse.from(job);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to store uploaded video", exception);
        }
    }

    @Transactional(readOnly = true)
    public JobStatusResponse getJobStatus(UUID jobId) {
        ProcessingJob job = processingJobRepository.findById(jobId)
                .orElseThrow(() -> new JobNotFoundException(jobId));

        Map<String, String> processedFiles = null;
        if (job.getStatus() == JobStatus.COMPLETED) {
            processedFiles = buildProcessedFiles(jobId);
        }

        return new JobStatusResponse(
                job.getId().toString(),
                job.getStatus().toApiValue(),
                job.getOriginalFilename(),
                processedFiles
        );
    }

    private Map<String, String> buildProcessedFiles(UUID jobId) {
        String id = jobId.toString();
        Map<String, String> files = new LinkedHashMap<>();
        files.put("thumbnail", "/processed_media/" + id + "/thumbnail.jpg");
        files.put("audio", "/processed_media/" + id + "/audio.mp3");
        files.put("video_480p", "/processed_media/" + id + "/video_480p.mp4");
        return files;
    }

    private String sanitizeFilename(String originalFilename) {
        String fallbackName = "uploaded-video.mp4";
        String candidate = Optional.ofNullable(originalFilename)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .orElse(fallbackName);

        candidate = candidate.replace("\\", "_").replace("/", "_");
        if (candidate.equals(".") || candidate.equals("..")) {
            return fallbackName;
        }
        return candidate;
    }
}
