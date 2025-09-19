package org.example.digitalwallet.service;

import org.example.digitalwallet.dto.ApproveTransactionRequest;
import org.example.digitalwallet.dto.DepositRequest;
import org.example.digitalwallet.dto.WithdrawRequest;
import org.example.digitalwallet.entity.Customer;
import org.example.digitalwallet.entity.Transaction;
import org.example.digitalwallet.entity.Wallet;
import org.example.digitalwallet.enums.Currency;
import org.example.digitalwallet.enums.OppositePartyType;
import org.example.digitalwallet.enums.TransactionStatus;
import org.example.digitalwallet.enums.TransactionType;
import org.example.digitalwallet.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private WalletService walletService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private TransactionService transactionService;

    private Customer customer;
    private Wallet wallet;
    private Transaction transaction;

    @BeforeEach
    void setUp() {
        customer = Customer.builder()
                .id(1L)
                .name("John")
                .surname("Doe")
                .tckn("12345678901")
                .build();

        wallet = Wallet.builder()
                .id(1L)
                .customer(customer)
                .name("Test Wallet")
                .currency(Currency.TRY)
                .activeForShopping(true)
                .activeForWithdraw(true)
                .balance(BigDecimal.valueOf(1000))
                .usableBalance(BigDecimal.valueOf(1000))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        transaction = Transaction.builder()
                .id(1L)
                .wallet(wallet)
                .amount(BigDecimal.valueOf(500))
                .type(TransactionType.DEPOSIT)
                .oppositePartyType(OppositePartyType.IBAN)
                .oppositeParty("Test IBAN")
                .status(TransactionStatus.APPROVED)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Test
    void deposit_SmallAmount_AutoApproved() {
        var request = DepositRequest.builder()
                .walletId(1L)
                .amount(BigDecimal.valueOf(500))
                .sourceType(OppositePartyType.IBAN)
                .source("Test IBAN")
                .build();

        when(walletService.findById(1L)).thenReturn(Optional.of(wallet));
        when(transactionRepository.save(any(Transaction.class))).thenReturn(transaction);

        try (MockedStatic<SecurityContextHolder> mockedSecurityContextHolder = mockStatic(SecurityContextHolder.class)) {
            mockedSecurityContextHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("testuser");

            var result = transactionService.deposit(request);

            assertNotNull(result);
            assertEquals(1L, result.getId());
            assertEquals(BigDecimal.valueOf(500), result.getAmount());
            assertEquals(TransactionType.DEPOSIT, result.getType());
            assertEquals(TransactionStatus.APPROVED, result.getStatus());

            verify(walletService).findById(1L);
            verify(transactionRepository).save(any(Transaction.class));
            verify(walletService).updateBalance(eq(1L), eq(BigDecimal.valueOf(500)), eq(BigDecimal.valueOf(500)),
                    eq(TransactionType.DEPOSIT), eq("Deposit approved"));
            verify(eventPublisher).publishEvent(any());
        }
    }

    @Test
    void deposit_LargeAmount_Pending() {
        var request = DepositRequest.builder()
                .walletId(1L)
                .amount(BigDecimal.valueOf(1500))
                .sourceType(OppositePartyType.IBAN)
                .source("Test IBAN")
                .build();

        var pendingTransaction = Transaction.builder()
                .id(1L)
                .wallet(wallet)
                .amount(BigDecimal.valueOf(1500))
                .type(TransactionType.DEPOSIT)
                .status(TransactionStatus.PENDING)
                .build();

        when(walletService.findById(1L)).thenReturn(Optional.of(wallet));
        when(transactionRepository.save(any(Transaction.class))).thenReturn(pendingTransaction);

        try (MockedStatic<SecurityContextHolder> mockedSecurityContextHolder = mockStatic(SecurityContextHolder.class)) {
            mockedSecurityContextHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("testuser");

            var result = transactionService.deposit(request);

            assertNotNull(result);
            assertEquals(TransactionStatus.PENDING, result.getStatus());
            verify(walletService).updateBalance(eq(1L), eq(BigDecimal.valueOf(1500)), isNull(),
                    eq(TransactionType.DEPOSIT), eq("Deposit pending"));
        }
    }

    @Test
    void deposit_WalletNotFound() {
        var request = DepositRequest.builder()
                .walletId(999L)
                .amount(BigDecimal.valueOf(500))
                .sourceType(OppositePartyType.IBAN)
                .source("Test IBAN")
                .build();

        when(walletService.findById(999L)).thenReturn(Optional.empty());

        var exception = assertThrows(IllegalArgumentException.class,
                () -> transactionService.deposit(request));

        assertEquals("Wallet not found with ID: 999", exception.getMessage());
        verify(walletService).findById(999L);
        verifyNoInteractions(transactionRepository);
    }

    @Test
    void deposit_InvalidAmount() {
        var request = DepositRequest.builder()
                .walletId(1L)
                .amount(BigDecimal.ZERO)
                .sourceType(OppositePartyType.IBAN)
                .source("Test IBAN")
                .build();

        when(walletService.findById(1L)).thenReturn(Optional.of(wallet));

        var exception = assertThrows(IllegalArgumentException.class,
                () -> transactionService.deposit(request));

        assertEquals("Deposit amount must be greater than 0", exception.getMessage());
    }

    @Test
    void withdraw_Success() {
        var request = WithdrawRequest.builder()
                .walletId(1L)
                .amount(BigDecimal.valueOf(500))
                .destinationType(OppositePartyType.IBAN)
                .destination("Test IBAN")
                .build();

        var withdrawTransaction = Transaction.builder()
                .id(1L)
                .wallet(wallet)
                .amount(BigDecimal.valueOf(500))
                .type(TransactionType.WITHDRAW)
                .status(TransactionStatus.APPROVED)
                .build();

        when(walletService.findByIdAndCustomerId(1L, 1L)).thenReturn(Optional.of(wallet));
        when(walletService.canWithdraw(1L, BigDecimal.valueOf(500))).thenReturn(true);
        when(transactionRepository.save(any(Transaction.class))).thenReturn(withdrawTransaction);

        try (MockedStatic<SecurityContextHolder> mockedSecurityContextHolder = mockStatic(SecurityContextHolder.class)) {
            mockedSecurityContextHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("testuser");

            var result = transactionService.withdraw(request, 1L);

            assertNotNull(result);
            assertEquals(TransactionType.WITHDRAW, result.getType());
            assertEquals(TransactionStatus.APPROVED, result.getStatus());

            verify(walletService).findByIdAndCustomerId(1L, 1L);
            verify(walletService).canWithdraw(1L, BigDecimal.valueOf(500));
            verify(transactionRepository).save(any(Transaction.class));
            verify(walletService).updateBalance(eq(1L), eq(BigDecimal.valueOf(-500)), eq(BigDecimal.valueOf(-500)),
                    eq(TransactionType.WITHDRAW), eq("Withdraw approved"));
        }
    }

    @Test
    void withdraw_InsufficientBalance() {
        var request = WithdrawRequest.builder()
                .walletId(1L)
                .amount(BigDecimal.valueOf(2000))
                .destinationType(OppositePartyType.IBAN)
                .destination("Test IBAN")
                .build();

        when(walletService.findByIdAndCustomerId(1L, 1L)).thenReturn(Optional.of(wallet));
        when(walletService.canWithdraw(1L, BigDecimal.valueOf(2000))).thenReturn(false);

        var exception = assertThrows(IllegalStateException.class,
                () -> transactionService.withdraw(request, 1L));

        assertEquals("Wallet cannot be used for withdraw or insufficient usable balance", exception.getMessage());
        verify(walletService).canWithdraw(1L, BigDecimal.valueOf(2000));
        verifyNoInteractions(transactionRepository);
    }

    @Test
    void approveOrDenyTransaction_Approve() {
        var request = ApproveTransactionRequest.builder()
                .transactionId(1L)
                .status(TransactionStatus.APPROVED)
                .build();

        var pendingTransaction = Transaction.builder()
                .id(1L)
                .wallet(wallet)
                .amount(BigDecimal.valueOf(1500))
                .type(TransactionType.DEPOSIT)
                .status(TransactionStatus.PENDING)
                .build();

        var approvedTransaction = Transaction.builder()
                .id(1L)
                .wallet(wallet)
                .amount(BigDecimal.valueOf(1500))
                .type(TransactionType.DEPOSIT)
                .status(TransactionStatus.APPROVED)
                .build();

        when(transactionRepository.findById(1L)).thenReturn(Optional.of(pendingTransaction));
        when(transactionRepository.save(pendingTransaction)).thenReturn(approvedTransaction);
        when(walletService.findById(1L)).thenReturn(Optional.of(wallet));

        try (MockedStatic<SecurityContextHolder> mockedSecurityContextHolder = mockStatic(SecurityContextHolder.class)) {
            mockedSecurityContextHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("testuser");

            var result = transactionService.approveOrDenyTransaction(request);

            assertNotNull(result);
            assertEquals(TransactionStatus.APPROVED, result.getStatus());

            verify(transactionRepository).findById(1L);
            verify(transactionRepository).save(pendingTransaction);
            verify(walletService).updateBalance(eq(1L), isNull(), eq(BigDecimal.valueOf(1500)),
                    eq(TransactionType.DEPOSIT), eq("Deposit transaction approved"));
            verify(eventPublisher).publishEvent(any());
        }
    }

    @Test
    void approveOrDenyTransaction_Deny() {
        var request = ApproveTransactionRequest.builder()
                .transactionId(1L)
                .status(TransactionStatus.DENIED)
                .build();

        var pendingTransaction = Transaction.builder()
                .id(1L)
                .wallet(wallet)
                .amount(BigDecimal.valueOf(1500))
                .type(TransactionType.DEPOSIT)
                .status(TransactionStatus.PENDING)
                .build();

        when(transactionRepository.findById(1L)).thenReturn(Optional.of(pendingTransaction));
        when(transactionRepository.save(pendingTransaction)).thenReturn(pendingTransaction);
        when(walletService.findById(1L)).thenReturn(Optional.of(wallet));

        try (MockedStatic<SecurityContextHolder> mockedSecurityContextHolder = mockStatic(SecurityContextHolder.class)) {
            mockedSecurityContextHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("testuser");

            var result = transactionService.approveOrDenyTransaction(request);

            assertEquals(TransactionStatus.DENIED, result.getStatus());
            verify(walletService).updateBalance(eq(1L), eq(BigDecimal.valueOf(-1500)), isNull(),
                    eq(TransactionType.DEPOSIT), eq("Deposit transaction denied"));
        }
    }

    @Test
    void approveOrDenyTransaction_NotPending() {
        var request = ApproveTransactionRequest.builder()
                .transactionId(1L)
                .status(TransactionStatus.APPROVED)
                .build();

        when(transactionRepository.findById(1L)).thenReturn(Optional.of(transaction)); // Already approved

        var exception = assertThrows(IllegalStateException.class,
                () -> transactionService.approveOrDenyTransaction(request));

        assertTrue(exception.getMessage().contains("not in PENDING status"));
        verify(transactionRepository).findById(1L);
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void approveOrDenyTransaction_TransactionNotFound() {
        var request = ApproveTransactionRequest.builder()
                .transactionId(999L)
                .status(TransactionStatus.APPROVED)
                .build();

        when(transactionRepository.findById(999L)).thenReturn(Optional.empty());

        var exception = assertThrows(IllegalArgumentException.class,
                () -> transactionService.approveOrDenyTransaction(request));

        assertEquals("Transaction not found with ID: 999", exception.getMessage());
        verify(transactionRepository).findById(999L);
    }

    @Test
    void getTransactionsForWallet_Success() {
        var transactionPage = new PageImpl<>(List.of(transaction));

        when(walletService.findByIdAndCustomerId(1L, 1L)).thenReturn(Optional.of(wallet));
        when(transactionRepository.findByWalletId(eq(1L), any(Pageable.class))).thenReturn(transactionPage);

        var result = transactionService.getTransactionsForWallet(1L, 1L, 0, 10);

        assertNotNull(result);
        assertEquals(1L, result.getWalletId());
        assertEquals("Test Wallet", result.getWalletName());
        assertEquals(1, result.getTotalTransactions());
        assertEquals(1, result.getTransactions().size());
        assertEquals(0, result.getPage());
        assertEquals(10, result.getSize());
        assertFalse(result.getHasNext());

        verify(walletService).findByIdAndCustomerId(1L, 1L);
        verify(transactionRepository).findByWalletId(eq(1L), any(Pageable.class));
    }

    @Test
    void getPendingTransactions_Success() {
        var pendingTransactions = List.of(transaction);
        when(transactionRepository.findByStatus(TransactionStatus.PENDING)).thenReturn(pendingTransactions);

        var result = transactionService.getPendingTransactions();

        assertEquals(1, result.size());
        verify(transactionRepository).findByStatus(TransactionStatus.PENDING);
    }

    @Test
    void getTransaction_Success() {
        when(transactionRepository.findById(1L)).thenReturn(Optional.of(transaction));

        var result = transactionService.getTransaction(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals(TransactionType.DEPOSIT, result.getType());
        verify(transactionRepository).findById(1L);
    }

    @Test
    void getTransaction_NotFound() {
        when(transactionRepository.findById(999L)).thenReturn(Optional.empty());

        var exception = assertThrows(IllegalArgumentException.class,
                () -> transactionService.getTransaction(999L));

        assertEquals("Transaction not found with ID: 999", exception.getMessage());
        verify(transactionRepository).findById(999L);
    }
}