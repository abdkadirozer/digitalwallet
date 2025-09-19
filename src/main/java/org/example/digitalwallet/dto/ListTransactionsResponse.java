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
public class ListTransactionsResponse {

    private Long walletId;

    private String walletName;

    private List<TransactionResponse> transactions;

    private Integer totalTransactions;

    private Integer page;

    private Integer size;

    private Boolean hasNext;

}