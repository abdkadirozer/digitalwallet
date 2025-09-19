package org.example.digitalwallet.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.annotation.Idempotent;
import org.example.digitalwallet.dto.*;
import org.example.digitalwallet.service.TransactionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Slf4j
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping("/deposit")
    @PreAuthorize("@authorizationService.canAccessWallet(#request.walletId)")
    @Idempotent("deposit")
    public ResponseEntity<ApiResponse<TransactionResponse>> deposit(@Valid @RequestBody DepositRequest request) {
        log.info("Processing deposit request for wallet: {}", request.getWalletId());

        try {
            var transaction = transactionService.deposit(request);

            var apiResponse = ApiResponse.success(transaction, "Deposit processed successfully");
            return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);

        } catch (IllegalArgumentException | IllegalStateException e) {
            log.warn("Deposit failed: {}", e.getMessage());
            var errorResponse = ApiResponse.<TransactionResponse>error(e.getMessage(), "/api/transactions/deposit");
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            log.error("Unexpected error during deposit", e);
            var errorResponse = ApiResponse.<TransactionResponse>error("Internal server error", "/api/transactions/deposit");
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @PostMapping("/withdraw")
    @PreAuthorize("@authorizationService.canAccessWallet(#request.walletId) and @authorizationService.canAccessCustomerData(#customerId)")
    @Idempotent("withdraw")
    public ResponseEntity<ApiResponse<TransactionResponse>> withdraw(
            @Valid @RequestBody WithdrawRequest request,
            @RequestHeader("X-Customer-Id") Long customerId) {

        log.info("Processing withdraw request for wallet: {} by customer: {}", request.getWalletId(), customerId);

        try {
            var transaction = transactionService.withdraw(request, customerId);

            var apiResponse = ApiResponse.success(transaction, "Withdrawal processed successfully");
            return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);

        } catch (IllegalArgumentException | IllegalStateException e) {
            log.warn("Withdrawal failed: {}", e.getMessage());
            var errorResponse = ApiResponse.<TransactionResponse>error(e.getMessage(), "/api/transactions/withdraw");
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            log.error("Unexpected error during withdrawal", e);
            var errorResponse = ApiResponse.<TransactionResponse>error("Internal server error", "/api/transactions/withdraw");
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/wallet/{walletId}/customer/{customerId}")
    @PreAuthorize("@authorizationService.canAccessWallet(#walletId) and @authorizationService.canAccessCustomerData(#customerId)")
    public ResponseEntity<ApiResponse<ListTransactionsResponse>> getTransactionsForWallet(
            @PathVariable Long walletId,
            @PathVariable Long customerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        log.info("Getting transactions for wallet: {} and customer: {}", walletId, customerId);

        try {
            var transactions = transactionService.getTransactionsForWallet(walletId, customerId, page, size);

            var apiResponse = ApiResponse.success(transactions, "Transactions retrieved successfully");
            return ResponseEntity.ok(apiResponse);

        } catch (IllegalArgumentException e) {
            log.warn("Get transactions failed: {}", e.getMessage());
            var errorResponse = ApiResponse.<ListTransactionsResponse>error(e.getMessage(),
                "/api/transactions/wallet/" + walletId + "/customer/" + customerId);
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            log.error("Unexpected error retrieving transactions", e);
            var errorResponse = ApiResponse.<ListTransactionsResponse>error("Internal server error",
                "/api/transactions/wallet/" + walletId + "/customer/" + customerId);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @PutMapping("/{transactionId}/approve")
    @PreAuthorize("@authorizationService.isEmployee()")
    @Idempotent("approve_transaction")
    public ResponseEntity<ApiResponse<TransactionResponse>> approveOrDenyTransaction(
            @PathVariable Long transactionId,
            @Valid @RequestBody ApproveTransactionRequest request) {

        log.info("Processing approval request for transaction: {} with status: {}",
                transactionId, request.getStatus());

        try {
            // Ensure the transaction ID in the path matches the request body
            request.setTransactionId(transactionId);

            var transaction = transactionService.approveOrDenyTransaction(request);

            var message = request.getStatus().name().equals("APPROVED")
                ? "Transaction approved successfully"
                : "Transaction denied successfully";

            var apiResponse = ApiResponse.success(transaction, message);
            return ResponseEntity.ok(apiResponse);

        } catch (IllegalArgumentException | IllegalStateException e) {
            log.warn("Transaction approval failed: {}", e.getMessage());
            var errorResponse = ApiResponse.<TransactionResponse>error(e.getMessage(),
                "/api/transactions/" + transactionId + "/approve");
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            log.error("Unexpected error during transaction approval", e);
            var errorResponse = ApiResponse.<TransactionResponse>error("Internal server error",
                "/api/transactions/" + transactionId + "/approve");
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/pending")
    @PreAuthorize("@authorizationService.isEmployee()")
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> getPendingTransactions() {
        log.info("Getting all pending transactions");

        try {
            var pendingTransactions = transactionService.getPendingTransactions();

            var apiResponse = ApiResponse.success(pendingTransactions, "Pending transactions retrieved successfully");
            return ResponseEntity.ok(apiResponse);

        } catch (Exception e) {
            log.error("Unexpected error retrieving pending transactions", e);
            var errorResponse = ApiResponse.<List<TransactionResponse>>error("Internal server error",
                "/api/transactions/pending");
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/{transactionId}")
    @PreAuthorize("@authorizationService.isEmployee()")
    public ResponseEntity<ApiResponse<TransactionResponse>> getTransaction(@PathVariable Long transactionId) {
        log.info("Getting transaction by ID: {}", transactionId);

        try {
            var transaction = transactionService.getTransaction(transactionId);

            var apiResponse = ApiResponse.success(transaction, "Transaction retrieved successfully");
            return ResponseEntity.ok(apiResponse);

        } catch (IllegalArgumentException e) {
            log.warn("Get transaction failed: {}", e.getMessage());
            var errorResponse = ApiResponse.<TransactionResponse>error(e.getMessage(),
                "/api/transactions/" + transactionId);
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            log.error("Unexpected error retrieving transaction", e);
            var errorResponse = ApiResponse.<TransactionResponse>error("Internal server error",
                "/api/transactions/" + transactionId);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
}