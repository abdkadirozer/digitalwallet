package org.example.digitalwallet.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "wallet_id")
    private Long walletId;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "transaction_id")
    private Long transactionId;

    @Column(name = "username", nullable = false)
    private String username;

    @Column(name = "event_data", columnDefinition = "TEXT")
    private String eventData;

    @Column(name = "event_time", nullable = false)
    private LocalDateTime eventTime;

    @Column(name = "amount")
    private BigDecimal amount;

    @Column(name = "currency")
    private String currency;

    @Column(name = "ip_address")
    private String ipAddress;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "integrity_hash", nullable = false)
    private String integrityHash;

    @Column(name = "previous_hash")
    private String previousHash;

    @Column(name = "immutable", nullable = false)
    @Builder.Default
    private Boolean immutable = true;

    @PrePersist
    protected void onCreate() {
        if (eventTime == null) {
            eventTime = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        if (immutable && id != null) {
            throw new IllegalStateException("Audit log entries are immutable and cannot be modified");
        }
    }
}