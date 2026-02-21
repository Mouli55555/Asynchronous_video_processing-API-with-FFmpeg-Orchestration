package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.worker;

import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.config.AppProperties;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.domain.JobStatus;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.domain.ProcessingJob;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.queue.VideoJobMessage;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.repository.ProcessingJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoProcessingWorkerService {

    private final AppProperties appProperties;
    private final ProcessingJobRepository processingJobRepository;
    private final FFmpegExecutor ffmpegExecutor;

    public void process(VideoJobMessage message) {
        UUID jobId = message.jobId();
        try {
            updateStatus(jobId, JobStatus.PROCESSING);

            Path inputPath = Path.of(message.inputPath()).toAbsolutePath().normalize();
            Path outputDirectory = appProperties.getProcessedMediaDirPath().resolve(jobId.toString()).normalize();
            Files.createDirectories(outputDirectory);

            ProcessingStepResult thumbnailResult = ffmpegExecutor.execute(
                    jobId,
                    "thumbnail",
                    List.of(
                            "ffmpeg",
                            "-y",
                            "-i",
                            inputPath.toString(),
                            "-ss",
                            "00:00:02",
                            "-vframes",
                            "1",
                            "-s",
                            "640x360",
                            outputDirectory.resolve("thumbnail.jpg").toString()
                    )
            );

            ProcessingStepResult audioResult = ffmpegExecutor.execute(
                    jobId,
                    "audio",
                    List.of(
                            "ffmpeg",
                            "-y",
                            "-i",
                            inputPath.toString(),
                            "-vn",
                            "-ac",
                            "2",
                            "-b:a",
                            "192k",
                            outputDirectory.resolve("audio.mp3").toString()
                    )
            );

            ProcessingStepResult videoResult = ffmpegExecutor.execute(
                    jobId,
                    "video_480p",
                    List.of(
                            "ffmpeg",
                            "-y",
                            "-i",
                            inputPath.toString(),
                            "-vf",
                            "scale=-2:480",
                            outputDirectory.resolve("video_480p.mp4").toString()
                    )
            );

            boolean thumbnailOk = isSuccessfulOutput(thumbnailResult, outputDirectory.resolve("thumbnail.jpg"));
            boolean audioOk = isSuccessfulOutput(audioResult, outputDirectory.resolve("audio.mp3"));
            boolean videoOk = isSuccessfulOutput(videoResult, outputDirectory.resolve("video_480p.mp4"));

            int successfulSteps = (thumbnailOk ? 1 : 0) + (audioOk ? 1 : 0) + (videoOk ? 1 : 0);
            JobStatus finalStatus = resolveFinalStatus(successfulSteps);
            updateStatus(jobId, finalStatus);

            log.info(
                    "Processed job. jobId={}, status={}, steps={thumbnail:{},audio:{},video_480p:{}}",
                    jobId,
                    finalStatus,
                    thumbnailOk,
                    audioOk,
                    videoOk
            );
        } catch (Exception exception) {
            log.error("Failed processing job {}", jobId, exception);
            updateStatusSafely(jobId, JobStatus.FAILED);
        }
    }

    private boolean isSuccessfulOutput(ProcessingStepResult result, Path filePath) {
        if (!result.success()) {
            return false;
        }
        try {
            return Files.exists(filePath) && Files.size(filePath) > 0;
        } catch (IOException exception) {
            return false;
        }
    }

    private JobStatus resolveFinalStatus(int successfulSteps) {
        if (successfulSteps == 3) {
            return JobStatus.COMPLETED;
        }
        if (successfulSteps > 0) {
            return JobStatus.PARTIAL_FAILURE;
        }
        return JobStatus.FAILED;
    }

    @Transactional
    public void updateStatus(UUID jobId, JobStatus status) {
        ProcessingJob job = processingJobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found for worker: " + jobId));
        job.setStatus(status);
        processingJobRepository.save(job);
    }

    private void updateStatusSafely(UUID jobId, JobStatus status) {
        try {
            updateStatus(jobId, status);
        } catch (Exception ignored) {
            log.error("Failed to update status to {} for job {}", status, jobId);
        }
    }
}
