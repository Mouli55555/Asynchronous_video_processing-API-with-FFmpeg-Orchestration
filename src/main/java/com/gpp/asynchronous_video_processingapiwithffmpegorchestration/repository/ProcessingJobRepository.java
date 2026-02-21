package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.repository;

import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.domain.ProcessingJob;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ProcessingJobRepository extends JpaRepository<ProcessingJob, UUID> {
}
