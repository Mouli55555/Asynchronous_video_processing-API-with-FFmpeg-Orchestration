package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Files;

@Slf4j
@Component
@RequiredArgsConstructor
public class DirectoryInitializer implements ApplicationRunner {

    private final AppProperties appProperties;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        Files.createDirectories(appProperties.getUploadDirPath());
        Files.createDirectories(appProperties.getProcessedMediaDirPath());
        log.info("Upload directory: {}", appProperties.getUploadDirPath());
        log.info("Processed media directory: {}", appProperties.getProcessedMediaDirPath());
    }
}
