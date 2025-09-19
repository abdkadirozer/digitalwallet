package org.example.digitalwallet.event;

import lombok.Getter;
import org.example.digitalwallet.enums.TransactionStatus;
import org.example.digitalwallet.enums.TransactionType;

import java.math.BigDecimal;

@Getter
public class TransactionCreatedEvent extends WalletEvent {
    private final Long transactionId;
    private final BigDecimal amount;
    private final TransactionType type;
    private final TransactionStatus status;
    private final String oppositeParty;

    public TransactionCreatedEvent(Object source, Long walletId, Long customerId, String username,
                                   Long transactionId, BigDecimal amount, TransactionType type,
                                   TransactionStatus status, String oppositeParty) {
        super(source, walletId, customerId, "TRANSACTION_CREATED", username);
        this.transactionId = transactionId;
        this.amount = amount;
        this.type = type;
        this.status = status;
        this.oppositeParty = oppositeParty;
    }
}