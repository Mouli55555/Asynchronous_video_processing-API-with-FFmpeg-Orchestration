package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.worker;

import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.config.AppProperties;
import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.queue.VideoJobMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.worker-enabled", havingValue = "true")
public class VideoJobConsumer implements SmartLifecycle {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final AppProperties appProperties;
    private final VideoProcessingWorkerService workerService;

    private volatile boolean running;
    private Thread consumerThread;

    @Override
    public void start() {
        if (running) {
            return;
        }
        running = true;

        consumerThread = new Thread(this::consumeLoop, "video-job-consumer");
        consumerThread.setDaemon(true);
        consumerThread.start();
        log.info("Video worker consumer started");
    }

    @Override
    public void stop() {
        running = false;
        if (consumerThread != null) {
            consumerThread.interrupt();
        }
        log.info("Video worker consumer stopped");
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public boolean isAutoStartup() {
        return true;
    }

    @Override
    public int getPhase() {
        return Integer.MAX_VALUE;
    }

    private void consumeLoop() {
        Duration pollTimeout = Duration.ofSeconds(appProperties.getQueuePollTimeoutSeconds());
        while (running) {
            try {
                String payload = redisTemplate.opsForList().leftPop(appProperties.getQueueName(), pollTimeout);
                if (payload == null) {
                    continue;
                }

                VideoJobMessage message = objectMapper.readValue(payload, VideoJobMessage.class);
                workerService.process(message);
            } catch (Exception exception) {
                if (Thread.currentThread().isInterrupted()) {
                    running = false;
                    continue;
                }
                log.error("Error in worker consumer loop", exception);
            }
        }
    }
}
