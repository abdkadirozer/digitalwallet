package org.example.digitalwallet.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.config.CacheConfig;
import org.example.digitalwallet.dto.*;
import org.example.digitalwallet.entity.Transaction;
import org.example.digitalwallet.enums.TransactionStatus;
import org.example.digitalwallet.enums.TransactionType;
import org.example.digitalwallet.event.TransactionApprovedEvent;
import org.example.digitalwallet.event.TransactionCreatedEvent;
import org.example.digitalwallet.repository.TransactionRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final WalletService walletService;
    private final ApplicationEventPublisher eventPublisher;

    private static final BigDecimal APPROVAL_THRESHOLD = new BigDecimal("1000");

    public TransactionResponse deposit(DepositRequest request) {
        log.info("Processing deposit request for wallet ID: {} with amount: {}",
                request.getWalletId(), request.getAmount());

        var wallet = walletService.findById(request.getWalletId())
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + request.getWalletId()));

        validateDepositRequest(request);

        var status = determineTransactionStatus(request.getAmount());

        var transaction = Transaction.builder()
                .wallet(wallet)
                .amount(request.getAmount())
                .type(TransactionType.DEPOSIT)
                .oppositePartyType(request.getSourceType())
                .oppositeParty(request.getSource())
                .status(status)
                .build();

        var savedTransaction = transactionRepository.save(transaction);

        // Update wallet balances based on status
        updateWalletBalancesForDeposit(wallet.getId(), request.getAmount(), status);

        // Publish transaction created event
        var username = getCurrentUsername();
        eventPublisher.publishEvent(new TransactionCreatedEvent(
                this,
                wallet.getId(),
                wallet.getCustomer().getId(),
                username,
                savedTransaction.getId(),
                savedTransaction.getAmount(),
                savedTransaction.getType(),
                savedTransaction.getStatus(),
                savedTransaction.getOppositeParty()
        ));

        log.info("Deposit transaction created with ID: {} and status: {}", savedTransaction.getId(), status);
        return mapToTransactionResponse(savedTransaction);
    }

    public TransactionResponse withdraw(WithdrawRequest request, Long customerId) {
        log.info("Processing withdraw request for wallet ID: {} with amount: {}",
                request.getWalletId(), request.getAmount());

        var wallet = walletService.findByIdAndCustomerId(request.getWalletId(), customerId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + request.getWalletId() + " for customer: " + customerId));

        validateWithdrawRequest(request, wallet.getId());

        var status = determineTransactionStatus(request.getAmount());

        var transaction = Transaction.builder()
                .wallet(wallet)
                .amount(request.getAmount())
                .type(TransactionType.WITHDRAW)
                .oppositePartyType(request.getDestinationType())
                .oppositeParty(request.getDestination())
                .status(status)
                .build();

        var savedTransaction = transactionRepository.save(transaction);

        // Update wallet balances based on status
        updateWalletBalancesForWithdraw(wallet.getId(), request.getAmount(), status);

        // Publish transaction created event
        var username = getCurrentUsername();
        eventPublisher.publishEvent(new TransactionCreatedEvent(
                this,
                wallet.getId(),
                wallet.getCustomer().getId(),
                username,
                savedTransaction.getId(),
                savedTransaction.getAmount(),
                savedTransaction.getType(),
                savedTransaction.getStatus(),
                savedTransaction.getOppositeParty()
        ));

        log.info("Withdraw transaction created with ID: {} and status: {}", savedTransaction.getId(), status);
        return mapToTransactionResponse(savedTransaction);
    }

    @Transactional(readOnly = true)
    public ListTransactionsResponse getTransactionsForWallet(Long walletId, Long customerId, int page, int size) {
        log.debug("Getting transactions for wallet ID: {} and customer: {}", walletId, customerId);

        var wallet = walletService.findByIdAndCustomerId(walletId, customerId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + walletId + " for customer: " + customerId));

        var pageable = PageRequest.of(page, size);
        var transactionPage = transactionRepository.findByWalletId(walletId, pageable);

        var transactionResponses = transactionPage.getContent().stream()
                .map(this::mapToTransactionResponse)
                .toList();

        return ListTransactionsResponse.builder()
                .walletId(wallet.getId())
                .walletName(wallet.getName())
                .transactions(transactionResponses)
                .totalTransactions((int) transactionPage.getTotalElements())
                .page(page)
                .size(size)
                .hasNext(transactionPage.hasNext())
                .build();
    }

    @CacheEvict(value = {CacheConfig.TRANSACTION_CACHE, CacheConfig.WALLET_BALANCE_CACHE}, allEntries = true)
    public TransactionResponse approveOrDenyTransaction(ApproveTransactionRequest request) {
        log.info("Processing approval request for transaction ID: {} with status: {} (evicting caches)",
                request.getTransactionId(), request.getStatus());

        var transaction = transactionRepository.findById(request.getTransactionId())
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found with ID: " + request.getTransactionId()));

        if (transaction.getStatus() != TransactionStatus.PENDING) {
            throw new IllegalStateException("Transaction is not in PENDING status. Current status: " + transaction.getStatus());
        }

        validateApprovalStatus(request.getStatus());

        var previousStatus = transaction.getStatus();
        var wallet = transaction.getWallet();
        var oldBalance = wallet.getBalance();
        var oldUsableBalance = wallet.getUsableBalance();

        transaction.setStatus(request.getStatus());
        var updatedTransaction = transactionRepository.save(transaction);

        // Apply balance changes based on approval decision
        applyBalanceChangesAfterApproval(transaction, previousStatus, request.getStatus());

        // Get updated balance after changes
        var updatedWallet = walletService.findById(wallet.getId()).orElse(wallet);

        // Publish transaction approved event
        var username = getCurrentUsername();
        eventPublisher.publishEvent(new TransactionApprovedEvent(
                this,
                wallet.getId(),
                wallet.getCustomer().getId(),
                username,
                transaction.getId(),
                transaction.getAmount(),
                transaction.getType(),
                previousStatus,
                request.getStatus(),
                oldBalance,
                updatedWallet.getBalance(),
                oldUsableBalance,
                updatedWallet.getUsableBalance()
        ));

        log.info("Transaction {} status changed from {} to {}",
                transaction.getId(), previousStatus, request.getStatus());

        return mapToTransactionResponse(updatedTransaction);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.TRANSACTION_CACHE, key = "'pending'")
    public List<TransactionResponse> getPendingTransactions() {
        log.debug("Getting all pending transactions (cache miss)");

        var pendingTransactions = transactionRepository.findByStatus(TransactionStatus.PENDING);

        return pendingTransactions.stream()
                .map(this::mapToTransactionResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.TRANSACTION_CACHE, key = "#transactionId")
    public TransactionResponse getTransaction(Long transactionId) {
        log.debug("Getting transaction by ID: {} (cache miss)", transactionId);

        var transaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new IllegalArgumentException("Transaction not found with ID: " + transactionId));

        return mapToTransactionResponse(transaction);
    }

    private TransactionStatus determineTransactionStatus(BigDecimal amount) {
        return amount.compareTo(APPROVAL_THRESHOLD) > 0
                ? TransactionStatus.PENDING
                : TransactionStatus.APPROVED;
    }

    private void updateWalletBalancesForDeposit(Long walletId, BigDecimal amount, TransactionStatus status) {
        if (status == TransactionStatus.APPROVED) {
            // Approved deposits update both balance and usable balance
            walletService.updateBalance(walletId, amount, amount, TransactionType.DEPOSIT, "Deposit approved");
        } else {
            // Pending deposits only update balance
            walletService.updateBalance(walletId, amount, null, TransactionType.DEPOSIT, "Deposit pending");
        }
    }

    private void updateWalletBalancesForWithdraw(Long walletId, BigDecimal amount, TransactionStatus status) {
        var negativeAmount = amount.negate();

        if (status == TransactionStatus.APPROVED) {
            // Approved withdraws update both balance and usable balance
            walletService.updateBalance(walletId, negativeAmount, negativeAmount, TransactionType.WITHDRAW, "Withdraw approved");
        } else {
            // Pending withdraws only update usable balance
            walletService.updateBalance(walletId, null, negativeAmount, TransactionType.WITHDRAW, "Withdraw pending");
        }
    }

    private void applyBalanceChangesAfterApproval(Transaction transaction, TransactionStatus previousStatus, TransactionStatus newStatus) {
        if (previousStatus != TransactionStatus.PENDING || newStatus == TransactionStatus.PENDING) {
            return; // No balance changes needed
        }

        var walletId = transaction.getWallet().getId();
        var amount = transaction.getAmount();

        if (transaction.getType() == TransactionType.DEPOSIT) {
            if (newStatus == TransactionStatus.APPROVED) {
                // Add to usable balance (balance was already updated when pending)
                walletService.updateBalance(walletId, null, amount, TransactionType.DEPOSIT, "Deposit transaction approved");
            } else if (newStatus == TransactionStatus.DENIED) {
                // Remove from balance (was added when pending)
                walletService.updateBalance(walletId, amount.negate(), null, TransactionType.DEPOSIT, "Deposit transaction denied");
            }
        } else if (transaction.getType() == TransactionType.WITHDRAW) {
            if (newStatus == TransactionStatus.APPROVED) {
                // Remove from balance (usable balance was already updated when pending)
                walletService.updateBalance(walletId, amount.negate(), null, TransactionType.WITHDRAW, "Withdraw transaction approved");
            } else if (newStatus == TransactionStatus.DENIED) {
                // Add back to usable balance (was removed when pending)
                walletService.updateBalance(walletId, null, amount, TransactionType.WITHDRAW, "Withdraw transaction denied");
            }
        }
    }

    private void validateDepositRequest(DepositRequest request) {
        if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Deposit amount must be greater than 0");
        }

        if (request.getSource() == null || request.getSource().trim().isEmpty()) {
            throw new IllegalArgumentException("Deposit source cannot be null or empty");
        }
    }

    private void validateWithdrawRequest(WithdrawRequest request, Long walletId) {
        if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Withdraw amount must be greater than 0");
        }

        if (request.getDestination() == null || request.getDestination().trim().isEmpty()) {
            throw new IllegalArgumentException("Withdraw destination cannot be null or empty");
        }

        if (!walletService.canWithdraw(walletId, request.getAmount())) {
            throw new IllegalStateException("Wallet cannot be used for withdraw or insufficient usable balance");
        }
    }

    private void validateApprovalStatus(TransactionStatus status) {
        if (status != TransactionStatus.APPROVED && status != TransactionStatus.DENIED) {
            throw new IllegalArgumentException("Status must be either APPROVED or DENIED");
        }
    }

    private String getCurrentUsername() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }

    private TransactionResponse mapToTransactionResponse(Transaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .walletId(transaction.getWallet().getId())
                .walletName(transaction.getWallet().getName())
                .amount(transaction.getAmount())
                .type(transaction.getType())
                .oppositePartyType(transaction.getOppositePartyType())
                .oppositeParty(transaction.getOppositeParty())
                .status(transaction.getStatus())
                .createdAt(transaction.getCreatedAt())
                .updatedAt(transaction.getUpdatedAt())
                .build();
    }
}