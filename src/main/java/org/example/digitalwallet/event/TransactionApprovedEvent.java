package org.example.digitalwallet.event;

import lombok.Getter;
import org.example.digitalwallet.enums.TransactionStatus;
import org.example.digitalwallet.enums.TransactionType;

import java.math.BigDecimal;

@Getter
public class TransactionApprovedEvent extends WalletEvent {
    private final Long transactionId;
    private final BigDecimal amount;
    private final TransactionType type;
    private final TransactionStatus previousStatus;
    private final TransactionStatus newStatus;
    private final BigDecimal oldBalance;
    private final BigDecimal newBalance;
    private final BigDecimal oldUsableBalance;
    private final BigDecimal newUsableBalance;

    public TransactionApprovedEvent(Object source, Long walletId, Long customerId, String username,
                                    Long transactionId, BigDecimal amount, TransactionType type,
                                    TransactionStatus previousStatus, TransactionStatus newStatus,
                                    BigDecimal oldBalance, BigDecimal newBalance,
                                    BigDecimal oldUsableBalance, BigDecimal newUsableBalance) {
        super(source, walletId, customerId, "TRANSACTION_APPROVED", username);
        this.transactionId = transactionId;
        this.amount = amount;
        this.type = type;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.oldBalance = oldBalance;
        this.newBalance = newBalance;
        this.oldUsableBalance = oldUsableBalance;
        this.newUsableBalance = newUsableBalance;
    }
}