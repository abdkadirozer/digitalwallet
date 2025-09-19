package org.example.digitalwallet.event;

import lombok.Getter;
import org.example.digitalwallet.enums.TransactionType;

import java.math.BigDecimal;

@Getter
public class BalanceChangedEvent extends WalletEvent {
    private final BigDecimal oldBalance;
    private final BigDecimal newBalance;
    private final BigDecimal oldUsableBalance;
    private final BigDecimal newUsableBalance;
    private final TransactionType cause;
    private final String reason;

    public BalanceChangedEvent(Object source, Long walletId, Long customerId, String username,
                               BigDecimal oldBalance, BigDecimal newBalance,
                               BigDecimal oldUsableBalance, BigDecimal newUsableBalance,
                               TransactionType cause, String reason) {
        super(source, walletId, customerId, "BALANCE_CHANGED", username);
        this.oldBalance = oldBalance;
        this.newBalance = newBalance;
        this.oldUsableBalance = oldUsableBalance;
        this.newUsableBalance = newUsableBalance;
        this.cause = cause;
        this.reason = reason;
    }
}