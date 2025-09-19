package org.example.digitalwallet.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import org.example.digitalwallet.enums.TransactionStatus;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApproveTransactionRequest {

    @NotNull(message = "Transaction ID is required")
    private Long transactionId;

    @NotNull(message = "Status is required")
    private TransactionStatus status;

}