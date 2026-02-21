package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.controller;

import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.dto.JobStatusResponse;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.dto.UploadVideoResponse;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.service.VideoJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/videos")
@RequiredArgsConstructor
public class VideoController {

    private final VideoJobService videoJobService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadVideoResponse> uploadVideo(@RequestPart("video") MultipartFile videoFile) {
        UploadVideoResponse response = videoJobService.enqueueVideoProcessing(videoFile);
        return ResponseEntity.accepted().body(response);
    }

    @GetMapping("/{jobId}")
    public ResponseEntity<JobStatusResponse> getVideoJobStatus(@PathVariable UUID jobId) {
        return ResponseEntity.ok(videoJobService.getJobStatus(jobId));
    }
}
