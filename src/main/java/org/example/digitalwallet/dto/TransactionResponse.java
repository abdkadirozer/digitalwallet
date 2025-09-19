package org.example.digitalwallet.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import org.example.digitalwallet.enums.TransactionType;
import org.example.digitalwallet.enums.OppositePartyType;
import org.example.digitalwallet.enums.TransactionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionResponse {

    private Long id;

    private Long walletId;

    private String walletName;

    private BigDecimal amount;

    private TransactionType type;

    private OppositePartyType oppositePartyType;

    private String oppositeParty;

    private TransactionStatus status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

}