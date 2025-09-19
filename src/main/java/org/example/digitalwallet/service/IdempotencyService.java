package org.example.digitalwallet.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.entity.IdempotencyKey;
import org.example.digitalwallet.repository.IdempotencyKeyRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class IdempotencyService {

    private final IdempotencyKeyRepository idempotencyKeyRepository;

    private final ObjectMapper objectMapper;

    public boolean isOperationInProgress(String idempotencyKey) {
        var username = getCurrentUsername();
        var existingKey = idempotencyKeyRepository.findByKeyValueAndUsername(idempotencyKey, username);
        return existingKey.map(IdempotencyKey::isProcessing).orElse(false);
    }

    public Optional<IdempotencyKey> getExistingOperation(String idempotencyKey) {
        var username = getCurrentUsername();
        return idempotencyKeyRepository.findByKeyValueAndUsername(idempotencyKey, username);
    }

    public IdempotencyKey startOperation(String idempotencyKey, String operation, Object requestData) {
        var username = getCurrentUsername();

        // Check if operation already exists
        var existing = idempotencyKeyRepository.findByKeyValueAndUsername(idempotencyKey, username);
        if (existing.isPresent()) {
            var existingOp = existing.get();
            if (existingOp.isProcessing()) {
                throw new IllegalStateException("Operation already in progress for idempotency key: " + idempotencyKey);
            } else if (existingOp.isCompleted()) {
                log.info("Returning existing completed operation for key: {}", idempotencyKey);
                return existingOp;
            }
        }

        try {
            var requestJson = objectMapper.writeValueAsString(requestData);

            var idempotencyEntry = IdempotencyKey.builder()
                .keyValue(idempotencyKey)
                .operation(operation)
                .username(username)
                .requestData(requestJson)
                .processingStatus("PROCESSING")
                .createdAt(LocalDateTime.now())
                .ttl(24L) // 24 hours
                .build();

            var saved = idempotencyKeyRepository.save(idempotencyEntry);
            log.info("Started idempotent operation: {} for user: {} with key: {}", operation, username, idempotencyKey);
            return saved;

        } catch (Exception e) {
            log.error("Failed to start idempotent operation", e);
            throw new RuntimeException("Failed to start idempotent operation: " + e.getMessage());
        }
    }

    public void completeOperation(String idempotencyKey, Object responseData, int statusCode) {
        var username = getCurrentUsername();
        var existing = idempotencyKeyRepository.findByKeyValueAndUsername(idempotencyKey, username);

        if (existing.isEmpty()) {
            log.warn("Attempting to complete non-existent idempotent operation: {}", idempotencyKey);
            return;
        }

        try {
            var idempotencyEntry = existing.get();
            var responseJson = objectMapper.writeValueAsString(responseData);

            idempotencyEntry.setResponseData(responseJson);
            idempotencyEntry.setResponseStatus(statusCode);
            idempotencyEntry.setProcessingStatus("COMPLETED");
            idempotencyEntry.setCompletedAt(LocalDateTime.now());

            idempotencyKeyRepository.save(idempotencyEntry);
            log.info("Completed idempotent operation for key: {} with status: {}", idempotencyKey, statusCode);

        } catch (Exception e) {
            log.error("Failed to complete idempotent operation", e);
            failOperation(idempotencyKey, "Failed to serialize response: " + e.getMessage());
        }
    }

    public void failOperation(String idempotencyKey, String errorMessage) {
        var username = getCurrentUsername();
        var existing = idempotencyKeyRepository.findByKeyValueAndUsername(idempotencyKey, username);

        if (existing.isEmpty()) {
            log.warn("Attempting to fail non-existent idempotent operation: {}", idempotencyKey);
            return;
        }

        var idempotencyEntry = existing.get();
        idempotencyEntry.setProcessingStatus("FAILED");
        idempotencyEntry.setResponseData(errorMessage);
        idempotencyEntry.setCompletedAt(LocalDateTime.now());

        idempotencyKeyRepository.save(idempotencyEntry);
        log.info("Failed idempotent operation for key: {} with error: {}", idempotencyKey, errorMessage);
    }

    public String generateIdempotencyKey() {
        return UUID.randomUUID().toString();
    }

    public void cleanupExpiredKeys() {
        var cutoffTime = LocalDateTime.now().minusDays(2); // Clean up keys older than 2 days
        try {
            idempotencyKeyRepository.deleteByCreatedAtBefore(cutoffTime);
            log.info("Cleaned up expired idempotency keys before: {}", cutoffTime);
        } catch (Exception e) {
            log.error("Failed to clean up expired idempotency keys", e);
        }
    }

    private String getCurrentUsername() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }

}
