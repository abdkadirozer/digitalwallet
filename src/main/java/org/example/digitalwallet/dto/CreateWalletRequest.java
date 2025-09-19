package org.example.digitalwallet.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import org.example.digitalwallet.enums.Currency;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateWalletRequest {

    @NotNull(message = "Customer ID is required")
    private Long customerId;

    @NotBlank(message = "Wallet name is required")
    private String walletName;

    @NotNull(message = "Currency is required")
    private Currency currency;

    @NotNull(message = "Active for shopping flag is required")
    private Boolean activeForShopping;

    @NotNull(message = "Active for withdraw flag is required")
    private Boolean activeForWithdraw;

}