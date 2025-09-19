package org.example.digitalwallet.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import org.example.digitalwallet.enums.Currency;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WalletResponse {

    private Long id;

    private Long customerId;

    private String customerName;

    private String walletName;

    private Currency currency;

    private Boolean activeForShopping;

    private Boolean activeForWithdraw;

    private BigDecimal balance;

    private BigDecimal usableBalance;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}