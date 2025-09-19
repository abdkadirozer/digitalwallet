package org.example.digitalwallet.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.entity.AuditLog;
import org.example.digitalwallet.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    private final ObjectMapper objectMapper;

    public AuditLog createAuditEntry(String eventType, Long walletId, Long customerId,
        Long transactionId, String username, Object eventData,
        BigDecimal amount, String currency) {
        try {
            var eventDataJson = objectMapper.writeValueAsString(eventData);
            var request = getCurrentRequest();

            var auditLogBuilder = AuditLog.builder()
                .eventType(eventType)
                .walletId(walletId)
                .customerId(customerId)
                .transactionId(transactionId)
                .username(username)
                .eventData(eventDataJson)
                .eventTime(LocalDateTime.now())
                .amount(amount)
                .currency(currency);

            if (request != null) {
                auditLogBuilder
                    .ipAddress(getClientIpAddress(request))
                    .userAgent(request.getHeader("User-Agent"));
            }

            var auditLog = auditLogBuilder.build();

            // Get the last audit entry for hash chaining
            var lastAuditEntry = auditLogRepository.findTopByOrderByIdDesc();
            var previousHash = lastAuditEntry.map(AuditLog::getIntegrityHash).orElse("GENESIS");
            auditLog.setPreviousHash(previousHash);

            // Generate integrity hash
            var hash = generateIntegrityHash(auditLog);
            auditLog.setIntegrityHash(hash);

            var savedEntry = auditLogRepository.save(auditLog);
            log.info("Created audit entry: {} for user: {} with hash: {}", eventType, username, hash);

            return savedEntry;

        } catch (Exception e) {
            log.error("Failed to create audit entry", e);
            throw new RuntimeException("Failed to create audit entry: " + e.getMessage());
        }
    }

    public List<AuditLog> getAuditTrailForCustomer(Long customerId, LocalDateTime from, LocalDateTime to) {
        return auditLogRepository.findByCustomerIdAndEventTimeBetweenOrderByEventTimeAsc(
            customerId, from, to);
    }

    public List<AuditLog> getAuditTrailForWallet(Long walletId, LocalDateTime from, LocalDateTime to) {
        return auditLogRepository.findByWalletIdAndEventTimeBetweenOrderByEventTimeAsc(
            walletId, from, to);
    }

    public List<AuditLog> getFinancialAuditTrail(LocalDateTime from, LocalDateTime to) {
        return auditLogRepository.findByEventTypeInAndEventTimeBetweenOrderByEventTimeAsc(
            List.of(
                "TRANSACTION_CREATED", "TRANSACTION_APPROVED", "TRANSACTION_DENIED",
                "WALLET_BALANCE_CHANGED", "DEPOSIT", "WITHDRAWAL"
            ), from, to
        );
    }

    public boolean verifyAuditTrailIntegrity() {
        var auditEntries = auditLogRepository.findAllByOrderByIdAsc();

        if (auditEntries.isEmpty()) {
            return true;
        }

        // Verify first entry
        var firstEntry = auditEntries.get(0);
        if (!"GENESIS".equals(firstEntry.getPreviousHash())) {
            log.error("First audit entry has invalid previous hash: {}", firstEntry.getPreviousHash());
            return false;
        }

        // Verify hash chain
        for (int i = 0; i < auditEntries.size(); i++) {
            var entry = auditEntries.get(i);

            // Verify current entry's hash
            var expectedHash = generateIntegrityHash(entry);
            if (!expectedHash.equals(entry.getIntegrityHash())) {
                log.error(
                    "Audit entry {} has invalid hash. Expected: {}, Actual: {}",
                    entry.getId(), expectedHash, entry.getIntegrityHash()
                );
                return false;
            }

            // Verify hash chain
            if (i > 0) {
                var previousEntry = auditEntries.get(i - 1);
                if (!previousEntry.getIntegrityHash().equals(entry.getPreviousHash())) {
                    log.error(
                        "Audit entry {} has broken hash chain. Expected: {}, Actual: {}",
                        entry.getId(), previousEntry.getIntegrityHash(), entry.getPreviousHash()
                    );
                    return false;
                }
            }
        }

        log.info("Audit trail integrity verification passed for {} entries", auditEntries.size());
        return true;
    }

    public List<AuditLog> generateComplianceReport(String eventType, LocalDateTime from, LocalDateTime to) {
        if (eventType != null) {
            return auditLogRepository.findByEventTypeAndEventTimeBetweenOrderByEventTimeAsc(
                eventType, from, to);
        } else {
            return auditLogRepository.findByEventTimeBetweenOrderByEventTimeAsc(from, to);
        }
    }

    public long countAuditEntriesInPeriod(LocalDateTime from, LocalDateTime to) {
        return auditLogRepository.countByEventTimeBetween(from, to);
    }

    private String generateIntegrityHash(AuditLog auditLog) {
        try {
            var dataToHash = String.format(
                "%s|%s|%s|%s|%s|%s|%s|%s",
                auditLog.getEventType(),
                auditLog.getWalletId(),
                auditLog.getCustomerId(),
                auditLog.getTransactionId(),
                auditLog.getUsername(),
                auditLog.getEventTime(),
                auditLog.getEventData(),
                auditLog.getPreviousHash()
            );

            var digest = MessageDigest.getInstance("SHA-256");
            var hash = digest.digest(dataToHash.getBytes(StandardCharsets.UTF_8));

            var hexString = new StringBuilder();
            for (byte b : hash) {
                var hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }

            return hexString.toString();
        } catch (Exception e) {
            log.error("Failed to generate integrity hash", e);
            throw new RuntimeException("Failed to generate integrity hash: " + e.getMessage());
        }
    }

    private HttpServletRequest getCurrentRequest() {
        var attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes) {
            return ((ServletRequestAttributes) attributes).getRequest();
        }
        return null;
    }

    private String getClientIpAddress(HttpServletRequest request) {
        var xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }

        var xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }

}
