package org.example.digitalwallet.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;
import org.springframework.data.redis.core.TimeToLive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@RedisHash("idempotency_keys")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IdempotencyKey {

    @Id
    private String keyValue;

    private String operation;
    private String username;
    private String requestData;
    private String responseData;
    private Integer responseStatus;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private String processingStatus; // PROCESSING, COMPLETED, FAILED

    @TimeToLive(unit = TimeUnit.HOURS)
    private Long ttl = 24L; // 24 hours default TTL

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    public boolean isProcessing() {
        return "PROCESSING".equals(processingStatus);
    }

    public boolean isCompleted() {
        return "COMPLETED".equals(processingStatus);
    }

    public boolean isFailed() {
        return "FAILED".equals(processingStatus);
    }
}