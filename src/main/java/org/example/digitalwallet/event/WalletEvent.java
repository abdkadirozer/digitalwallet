package org.example.digitalwallet.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
public abstract class WalletEvent extends ApplicationEvent {
    private final Long walletId;
    private final Long customerId;
    private final String eventType;
    private final LocalDateTime eventTime;
    private final String username;

    protected WalletEvent(Object source, Long walletId, Long customerId, String eventType, String username) {
        super(source);
        this.walletId = walletId;
        this.customerId = customerId;
        this.eventType = eventType;
        this.eventTime = LocalDateTime.now();
        this.username = username;
    }
}