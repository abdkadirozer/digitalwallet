package org.example.digitalwallet.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ListWalletsResponse {

    private Long customerId;

    private String customerName;

    private List<WalletResponse> wallets;

    private Integer totalWallets;

}