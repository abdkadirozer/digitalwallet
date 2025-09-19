package org.example.digitalwallet.service;

import org.example.digitalwallet.dto.CreateWalletRequest;
import org.example.digitalwallet.entity.Customer;
import org.example.digitalwallet.entity.Wallet;
import org.example.digitalwallet.enums.Currency;
import org.example.digitalwallet.enums.TransactionType;
import org.example.digitalwallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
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
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private CustomerService customerService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private WalletService walletService;

    private Customer customer;
    private Wallet wallet;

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
    }

    @Test
    void createWallet_Success() {
        var request = CreateWalletRequest.builder()
                .customerId(1L)
                .walletName("Test Wallet")
                .currency(Currency.TRY)
                .activeForShopping(true)
                .activeForWithdraw(true)
                .build();

        when(customerService.findById(1L)).thenReturn(Optional.of(customer));
        when(walletRepository.findByCustomerIdAndCurrency(1L, Currency.TRY)).thenReturn(List.of());
        when(walletRepository.save(any(Wallet.class))).thenAnswer(invocation -> {
            Wallet savedWallet = invocation.getArgument(0);
            savedWallet.setId(1L);
            return savedWallet;
        });

        try (MockedStatic<SecurityContextHolder> mockedSecurityContextHolder = mockStatic(SecurityContextHolder.class)) {
            mockedSecurityContextHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("testuser");

            var result = walletService.createWallet(request);

            assertNotNull(result);
            assertEquals(1L, result.getId());
            assertEquals("Test Wallet", result.getName());
            assertEquals(Currency.TRY, result.getCurrency());
            assertTrue(result.getActiveForShopping());
            assertTrue(result.getActiveForWithdraw());
            assertEquals(BigDecimal.ZERO, result.getBalance());
            assertEquals(BigDecimal.ZERO, result.getUsableBalance());

            verify(customerService).findById(1L);
            verify(walletRepository).save(any(Wallet.class));
            verify(eventPublisher).publishEvent(any());
        }
    }

    @Test
    void createWallet_CustomerNotFound() {
        var request = CreateWalletRequest.builder()
                .customerId(999L)
                .walletName("Test Wallet")
                .currency(Currency.TRY)
                .activeForShopping(true)
                .activeForWithdraw(true)
                .build();

        when(customerService.findById(999L)).thenReturn(Optional.empty());

        var exception = assertThrows(IllegalArgumentException.class,
                () -> walletService.createWallet(request));

        assertEquals("Customer not found with ID: 999", exception.getMessage());
        verify(customerService).findById(999L);
        verifyNoInteractions(walletRepository);
    }

    @Test
    void createWallet_DuplicateName() {
        var request = CreateWalletRequest.builder()
                .customerId(1L)
                .walletName("Test Wallet")
                .currency(Currency.TRY)
                .activeForShopping(true)
                .activeForWithdraw(true)
                .build();

        var existingWallet = Wallet.builder()
                .name("Test Wallet")
                .currency(Currency.TRY)
                .build();

        when(customerService.findById(1L)).thenReturn(Optional.of(customer));
        when(walletRepository.findByCustomerIdAndCurrency(1L, Currency.TRY))
                .thenReturn(List.of(existingWallet));

        var exception = assertThrows(IllegalArgumentException.class,
                () -> walletService.createWallet(request));

        assertTrue(exception.getMessage().contains("already exists"));
        verify(customerService).findById(1L);
        verify(walletRepository, never()).save(any());
    }

    @Test
    void createWallet_NullWalletName() {
        var request = CreateWalletRequest.builder()
                .customerId(1L)
                .walletName(null)
                .currency(Currency.TRY)
                .activeForShopping(true)
                .activeForWithdraw(true)
                .build();

        when(customerService.findById(1L)).thenReturn(Optional.of(customer));

        var exception = assertThrows(IllegalArgumentException.class,
                () -> walletService.createWallet(request));

        assertEquals("Wallet name cannot be null or empty", exception.getMessage());
    }

    @Test
    void findById_Success() {
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));

        var result = walletService.findById(1L);

        assertTrue(result.isPresent());
        assertEquals(wallet, result.get());
        verify(walletRepository).findById(1L);
    }

    @Test
    void findById_NotFound() {
        when(walletRepository.findById(999L)).thenReturn(Optional.empty());

        var result = walletService.findById(999L);

        assertFalse(result.isPresent());
        verify(walletRepository).findById(999L);
    }

    @Test
    void findByIdAndCustomerId_Success() {
        when(walletRepository.findByIdAndCustomerId(1L, 1L)).thenReturn(Optional.of(wallet));

        var result = walletService.findByIdAndCustomerId(1L, 1L);

        assertTrue(result.isPresent());
        assertEquals(wallet, result.get());
        verify(walletRepository).findByIdAndCustomerId(1L, 1L);
    }

    @Test
    void findByCustomerId_Success() {
        when(walletRepository.findByCustomerId(1L)).thenReturn(List.of(wallet));

        var result = walletService.findByCustomerId(1L);

        assertEquals(1, result.size());
        assertEquals(wallet, result.get(0));
        verify(walletRepository).findByCustomerId(1L);
    }

    @Test
    void updateBalance_Success() {
        var balanceChange = BigDecimal.valueOf(100);
        var usableBalanceChange = BigDecimal.valueOf(100);

        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(wallet)).thenReturn(wallet);

        try (MockedStatic<SecurityContextHolder> mockedSecurityContextHolder = mockStatic(SecurityContextHolder.class)) {
            mockedSecurityContextHolder.when(SecurityContextHolder::getContext).thenReturn(securityContext);
            when(securityContext.getAuthentication()).thenReturn(authentication);
            when(authentication.getName()).thenReturn("testuser");

            walletService.updateBalance(1L, balanceChange, usableBalanceChange,
                    TransactionType.DEPOSIT, "Test update");

            verify(walletRepository).findById(1L);
            verify(walletRepository).save(wallet);
            verify(eventPublisher).publishEvent(any());
        }
    }

    @Test
    void updateBalance_InsufficientUsableBalance() {
        var balanceChange = BigDecimal.valueOf(100);
        var usableBalanceChange = BigDecimal.valueOf(-2000); // More than available

        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));

        var exception = assertThrows(IllegalArgumentException.class,
                () -> walletService.updateBalance(1L, balanceChange, usableBalanceChange));

        assertEquals("Insufficient usable balance", exception.getMessage());
        verify(walletRepository).findById(1L);
        verify(walletRepository, never()).save(any());
    }

    @Test
    void updateBalance_WalletNotFound() {
        when(walletRepository.findById(999L)).thenReturn(Optional.empty());

        var exception = assertThrows(IllegalArgumentException.class,
                () -> walletService.updateBalance(999L, BigDecimal.TEN, BigDecimal.TEN));

        assertEquals("Wallet not found with ID: 999", exception.getMessage());
        verify(walletRepository).findById(999L);
        verify(walletRepository, never()).save(any());
    }

    @Test
    void canWithdraw_Success() {
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));

        var result = walletService.canWithdraw(1L, BigDecimal.valueOf(500));

        assertTrue(result);
        verify(walletRepository).findById(1L);
    }

    @Test
    void canWithdraw_InsufficientBalance() {
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));

        var result = walletService.canWithdraw(1L, BigDecimal.valueOf(2000));

        assertFalse(result);
        verify(walletRepository).findById(1L);
    }

    @Test
    void canWithdraw_NotActiveForWithdraw() {
        wallet.setActiveForWithdraw(false);
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));

        var result = walletService.canWithdraw(1L, BigDecimal.valueOf(500));

        assertFalse(result);
        verify(walletRepository).findById(1L);
    }

    @Test
    void canUsedForShopping_Success() {
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));

        var result = walletService.canUsedForShopping(1L);

        assertTrue(result);
        verify(walletRepository).findById(1L);
    }

    @Test
    void canUsedForShopping_NotActive() {
        wallet.setActiveForShopping(false);
        when(walletRepository.findById(1L)).thenReturn(Optional.of(wallet));

        var result = walletService.canUsedForShopping(1L);

        assertFalse(result);
        verify(walletRepository).findById(1L);
    }

    @Test
    void updateWalletSettings_Success() {
        when(walletRepository.findByIdAndCustomerId(1L, 1L)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(wallet)).thenReturn(wallet);

        var result = walletService.updateWalletSettings(1L, 1L, false, false);

        assertNotNull(result);
        assertFalse(result.getActiveForShopping());
        assertFalse(result.getActiveForWithdraw());
        verify(walletRepository).findByIdAndCustomerId(1L, 1L);
        verify(walletRepository).save(wallet);
    }

    @Test
    void getWalletsForCustomer_Success() {
        when(customerService.findById(1L)).thenReturn(Optional.of(customer));
        when(walletRepository.findByCustomerId(1L)).thenReturn(List.of(wallet));

        var result = walletService.getWalletsForCustomer(1L, null, null);

        assertNotNull(result);
        assertEquals(1L, result.getCustomerId());
        assertEquals("John Doe", result.getCustomerName());
        assertEquals(1, result.getTotalWallets());
        assertEquals(1, result.getWallets().size());

        var walletResponse = result.getWallets().get(0);
        assertEquals(1L, walletResponse.getId());
        assertEquals("Test Wallet", walletResponse.getWalletName());
        assertEquals(Currency.TRY, walletResponse.getCurrency());

        verify(customerService).findById(1L);
        verify(walletRepository).findByCustomerId(1L);
    }

    @Test
    void getWalletsForCustomer_WithCurrencyFilter() {
        when(customerService.findById(1L)).thenReturn(Optional.of(customer));
        when(walletRepository.findByCustomerIdAndCurrency(1L, Currency.TRY)).thenReturn(List.of(wallet));

        var result = walletService.getWalletsForCustomer(1L, Currency.TRY, null);

        assertNotNull(result);
        assertEquals(1, result.getTotalWallets());
        verify(walletRepository).findByCustomerIdAndCurrency(1L, Currency.TRY);
    }

    @Test
    void getWalletsForCustomer_CustomerNotFound() {
        when(customerService.findById(999L)).thenReturn(Optional.empty());

        var exception = assertThrows(IllegalArgumentException.class,
                () -> walletService.getWalletsForCustomer(999L, null, null));

        assertEquals("Customer not found with ID: 999", exception.getMessage());
        verify(customerService).findById(999L);
    }

    @Test
    void existsById_True() {
        when(walletRepository.existsById(1L)).thenReturn(true);

        var result = walletService.existsById(1L);

        assertTrue(result);
        verify(walletRepository).existsById(1L);
    }

    @Test
    void existsById_False() {
        when(walletRepository.existsById(999L)).thenReturn(false);

        var result = walletService.existsById(999L);

        assertFalse(result);
        verify(walletRepository).existsById(999L);
    }
}