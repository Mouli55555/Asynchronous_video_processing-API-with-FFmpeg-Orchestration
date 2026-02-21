package com.gpp.asynchronous_video_processingapiwithffmpegorchestration.queue;

import com.gpp.asynchronous_video_processingapiwithffmpegorchestration.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class VideoJobQueuePublisher {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final AppProperties appProperties;

    public void publish(VideoJobMessage jobMessage) {
        try {
            String payload = objectMapper.writeValueAsString(jobMessage);
            redisTemplate.opsForList().rightPush(appProperties.getQueueName(), payload);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Failed to serialize job payload for queue", exception);
        }
    }
}
