package org.example.digitalwallet.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.entity.AuditLog;
import org.example.digitalwallet.enums.Currency;
import org.example.digitalwallet.event.*;
import org.example.digitalwallet.repository.AuditLogRepository;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditEventListener {

    private final AuditLogRepository auditLogRepository;

    private final ObjectMapper objectMapper;

    private final AuditService auditService;

    @EventListener
    @Async("auditEventExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleWalletCreatedEvent(WalletCreatedEvent event) {
        try {
            Map<String, Object> eventData = new HashMap<>();
            eventData.put("walletName", event.getWalletName());
            eventData.put("currency", event.getCurrency());
            eventData.put("activeForShopping", event.isActiveForShopping());
            eventData.put("activeForWithdraw", event.isActiveForWithdraw());

            var auditLog = AuditLog.builder()
                .eventType(event.getEventType())
                .walletId(event.getWalletId())
                .customerId(event.getCustomerId())
                .username(event.getUsername())
                .eventData(objectMapper.writeValueAsString(eventData))
                .eventTime(event.getEventTime())
                .build();

            auditLogRepository.save(auditLog);
            log.info(
                "Audit log created for wallet creation: walletId={}, customerId={}",
                event.getWalletId(), event.getCustomerId()
            );

        } catch (Exception e) {
            log.error("Failed to create audit log for wallet creation event", e);
        }
    }

    @EventListener
    @Async("auditEventExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleTransactionCreatedEvent(TransactionCreatedEvent event) {
        try {
            Map<String, Object> eventData = new HashMap<>();
            eventData.put("transactionId", event.getTransactionId());
            eventData.put("amount", event.getAmount());
            eventData.put("type", event.getType());
            eventData.put("status", event.getStatus());
            eventData.put("oppositeParty", event.getOppositeParty());

            // Use the new AuditService with integrity verification for financial transactions
            auditService.createAuditEntry(
                event.getEventType(),
                event.getWalletId(),
                event.getCustomerId(),
                event.getTransactionId(),
                event.getUsername(),
                eventData,
                event.getAmount(),
                "TRY" // Default currency - could be extracted from wallet
            );

            log.info(
                "Audit log created for transaction creation: transactionId={}, walletId={}",
                event.getTransactionId(), event.getWalletId()
            );

        } catch (Exception e) {
            log.error("Failed to create audit log for transaction creation event", e);
        }
    }

    @EventListener
    @Async("auditEventExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleTransactionApprovedEvent(TransactionApprovedEvent event) {
        try {
            Map<String, Object> eventData = new HashMap<>();
            eventData.put("transactionId", event.getTransactionId());
            eventData.put("amount", event.getAmount());
            eventData.put("type", event.getType());
            eventData.put("previousStatus", event.getPreviousStatus());
            eventData.put("newStatus", event.getNewStatus());
            eventData.put("oldBalance", event.getOldBalance());
            eventData.put("newBalance", event.getNewBalance());
            eventData.put("oldUsableBalance", event.getOldUsableBalance());
            eventData.put("newUsableBalance", event.getNewUsableBalance());

            var auditLog = AuditLog.builder()
                .eventType(event.getEventType())
                .walletId(event.getWalletId())
                .customerId(event.getCustomerId())
                .transactionId(event.getTransactionId())
                .username(event.getUsername())
                .eventData(objectMapper.writeValueAsString(eventData))
                .eventTime(event.getEventTime())
                .build();

            auditLogRepository.save(auditLog);
            log.info(
                "Audit log created for transaction approval: transactionId={}, newStatus={}",
                event.getTransactionId(), event.getNewStatus()
            );

        } catch (Exception e) {
            log.error("Failed to create audit log for transaction approved event", e);
        }
    }

    @EventListener
    @Async("auditEventExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleBalanceChangedEvent(BalanceChangedEvent event) {
        try {
            Map<String, Object> eventData = new HashMap<>();
            eventData.put("oldBalance", event.getOldBalance());
            eventData.put("newBalance", event.getNewBalance());
            eventData.put("oldUsableBalance", event.getOldUsableBalance());
            eventData.put("newUsableBalance", event.getNewUsableBalance());
            eventData.put("cause", event.getCause());
            eventData.put("reason", event.getReason());

            var auditLog = AuditLog.builder()
                .eventType(event.getEventType())
                .walletId(event.getWalletId())
                .customerId(event.getCustomerId())
                .username(event.getUsername())
                .eventData(objectMapper.writeValueAsString(eventData))
                .eventTime(event.getEventTime())
                .build();

            auditLogRepository.save(auditLog);
            log.info(
                "Audit log created for balance change: walletId={}, reason={}",
                event.getWalletId(), event.getReason()
            );

        } catch (Exception e) {
            log.error("Failed to create audit log for balance changed event", e);
        }
    }

}