package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.worker;

import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class FFmpegExecutor {

    private final AppProperties appProperties;

    public ProcessingStepResult execute(UUID jobId, String stepName, List<String> command) {
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        Process process = null;
        ExecutorService streamExecutor = Executors.newFixedThreadPool(2);
        String stdout = "";
        String stderr = "";

        try {
            process = processBuilder.start();

            Process runningProcess = process;
            var stdoutFuture = streamExecutor.submit(() -> readStream(runningProcess.getInputStream()));
            var stderrFuture = streamExecutor.submit(() -> readStream(runningProcess.getErrorStream()));

            boolean completedInTime = process.waitFor(appProperties.getFfmpegTimeoutSeconds(), TimeUnit.SECONDS);
            if (!completedInTime) {
                process.destroy();
                if (!process.waitFor(5, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                }
            }

            stdout = stdoutFuture.get(15, TimeUnit.SECONDS);
            stderr = stderrFuture.get(15, TimeUnit.SECONDS);

            int exitCode = completedInTime ? process.exitValue() : -1;
            boolean success = completedInTime && exitCode == 0;

            if (!success) {
                log.error(
                        "FFmpeg step failed. jobId={}, step={}, timeout={}, exitCode={}, stderr={}",
                        jobId,
                        stepName,
                        !completedInTime,
                        exitCode,
                        trimForLogs(stderr)
                );
            }

            return new ProcessingStepResult(stepName, success, exitCode, !completedInTime, stdout, stderr);
        } catch (Exception exception) {
            log.error("FFmpeg step crashed. jobId={}, step={}", jobId, stepName, exception);
            return new ProcessingStepResult(stepName, false, -1, false, stdout, stderr + "\n" + exception.getMessage());
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
            streamExecutor.shutdownNow();
        }
    }

    private String readStream(InputStream inputStream) throws IOException {
        return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
    }

    private String trimForLogs(String value) {
        int maxLength = 1000;
        if (value == null) {
            return "";
        }
        if (value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength) + "...";
    }
}
