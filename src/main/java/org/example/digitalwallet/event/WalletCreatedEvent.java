package org.example.digitalwallet.event;

import lombok.Getter;
import org.example.digitalwallet.enums.Currency;

@Getter
public class WalletCreatedEvent extends WalletEvent {
    private final String walletName;
    private final Currency currency;
    private final boolean activeForShopping;
    private final boolean activeForWithdraw;

    public WalletCreatedEvent(Object source, Long walletId, Long customerId, String username,
                              String walletName, Currency currency, boolean activeForShopping, boolean activeForWithdraw) {
        super(source, walletId, customerId, "WALLET_CREATED", username);
        this.walletName = walletName;
        this.currency = currency;
        this.activeForShopping = activeForShopping;
        this.activeForWithdraw = activeForWithdraw;
    }
}