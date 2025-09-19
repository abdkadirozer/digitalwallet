package org.example.digitalwallet.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.config.CacheConfig;
import org.example.digitalwallet.dto.CreateWalletRequest;
import org.example.digitalwallet.dto.ListWalletsResponse;
import org.example.digitalwallet.dto.WalletResponse;
import org.example.digitalwallet.entity.Customer;
import org.example.digitalwallet.entity.Wallet;
import org.example.digitalwallet.enums.Currency;
import org.example.digitalwallet.enums.TransactionType;
import org.example.digitalwallet.event.BalanceChangedEvent;
import org.example.digitalwallet.event.WalletCreatedEvent;
import org.example.digitalwallet.repository.WalletRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class WalletService {

    private final WalletRepository walletRepository;
    private final CustomerService customerService;
    private final ApplicationEventPublisher eventPublisher;

    public Wallet createWallet(CreateWalletRequest request) {
        log.info("Creating wallet for customer ID: {}", request.getCustomerId());

        var customer = customerService.findById(request.getCustomerId())
                .orElseThrow(() -> new IllegalArgumentException("Customer not found with ID: " + request.getCustomerId()));

        validateWalletCreation(request, customer);

        var wallet = Wallet.builder()
                .customer(customer)
                .name(request.getWalletName().trim())
                .currency(request.getCurrency())
                .activeForShopping(request.getActiveForShopping())
                .activeForWithdraw(request.getActiveForWithdraw())
                .balance(BigDecimal.ZERO)
                .usableBalance(BigDecimal.ZERO)
                .build();

        var savedWallet = walletRepository.save(wallet);
        log.info("Wallet created successfully with ID: {} for customer: {}", savedWallet.getId(), customer.getId());

        // Publish wallet created event
        var username = getCurrentUsername();
        eventPublisher.publishEvent(new WalletCreatedEvent(
                this,
                savedWallet.getId(),
                customer.getId(),
                username,
                savedWallet.getName(),
                savedWallet.getCurrency(),
                savedWallet.getActiveForShopping(),
                savedWallet.getActiveForWithdraw()
        ));

        return savedWallet;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.WALLET_CACHE, key = "#walletId", unless = "#result.isEmpty()")
    public Optional<Wallet> findById(Long walletId) {
        log.debug("Finding wallet by ID: {} (cache miss)", walletId);
        return walletRepository.findById(walletId);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.WALLET_CACHE, key = "'wallet:' + #walletId + ':customer:' + #customerId", unless = "#result.isEmpty()")
    public Optional<Wallet> findByIdAndCustomerId(Long walletId, Long customerId) {
        log.debug("Finding wallet by ID: {} for customer: {} (cache miss)", walletId, customerId);
        return walletRepository.findByIdAndCustomerId(walletId, customerId);
    }

    @Transactional(readOnly = true)
    public List<Wallet> findByCustomerId(Long customerId) {
        log.debug("Finding wallets for customer: {}", customerId);
        return walletRepository.findByCustomerId(customerId);
    }

    @Transactional(readOnly = true)
    public List<Wallet> findByCustomerIdAndCurrency(Long customerId, Currency currency) {
        log.debug("Finding wallets for customer: {} with currency: {}", customerId, currency);
        return walletRepository.findByCustomerIdAndCurrency(customerId, currency);
    }

    @Transactional(readOnly = true)
    public ListWalletsResponse getWalletsForCustomer(Long customerId, Currency currency, BigDecimal minBalance) {
        log.debug("Getting wallets response for customer: {}", customerId);

        var customer = customerService.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found with ID: " + customerId));

        List<Wallet> wallets;
        if (currency != null) {
            wallets = walletRepository.findByCustomerIdAndCurrency(customerId, currency);
        } else if (minBalance != null) {
            wallets = walletRepository.findByCustomerIdAndBalanceGreaterThanEqual(customerId, minBalance);
        } else {
            wallets = walletRepository.findByCustomerId(customerId);
        }

        var walletResponses = wallets.stream()
                .map(this::mapToWalletResponse)
                .toList();

        return ListWalletsResponse.builder()
                .customerId(customer.getId())
                .customerName(customer.getName() + " " + customer.getSurname())
                .wallets(walletResponses)
                .totalWallets(walletResponses.size())
                .build();
    }

    @Transactional(readOnly = true)
    public WalletResponse getWalletResponse(Long walletId, Long customerId) {
        log.debug("Getting wallet response for ID: {} and customer: {}", walletId, customerId);

        var wallet = walletRepository.findByIdAndCustomerId(walletId, customerId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + walletId + " for customer: " + customerId));

        return mapToWalletResponse(wallet);
    }

    @CacheEvict(value = {CacheConfig.WALLET_CACHE, CacheConfig.WALLET_BALANCE_CACHE}, key = "#walletId")
    public void updateBalance(Long walletId, BigDecimal balanceChange, BigDecimal usableBalanceChange) {
        updateBalance(walletId, balanceChange, usableBalanceChange, null, "Balance update");
    }

    @CacheEvict(value = {CacheConfig.WALLET_CACHE, CacheConfig.WALLET_BALANCE_CACHE}, key = "#walletId")
    public void updateBalance(Long walletId, BigDecimal balanceChange, BigDecimal usableBalanceChange,
                             TransactionType cause, String reason) {
        log.info("Updating balance for wallet ID: {} - balance change: {}, usable balance change: {} (evicting cache)",
                walletId, balanceChange, usableBalanceChange);

        var wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + walletId));

        var oldBalance = wallet.getBalance();
        var oldUsableBalance = wallet.getUsableBalance();

        if (balanceChange != null) {
            wallet.setBalance(wallet.getBalance().add(balanceChange));
        }

        if (usableBalanceChange != null) {
            var newUsableBalance = wallet.getUsableBalance().add(usableBalanceChange);
            if (newUsableBalance.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Insufficient usable balance");
            }
            wallet.setUsableBalance(newUsableBalance);
        }

        walletRepository.save(wallet);
        log.info("Wallet balance updated successfully for ID: {}", walletId);

        // Publish balance changed event
        var username = getCurrentUsername();
        eventPublisher.publishEvent(new BalanceChangedEvent(
                this,
                walletId,
                wallet.getCustomer().getId(),
                username,
                oldBalance,
                wallet.getBalance(),
                oldUsableBalance,
                wallet.getUsableBalance(),
                cause,
                reason
        ));
    }

    @CacheEvict(value = CacheConfig.WALLET_CACHE, allEntries = true)
    public Wallet updateWalletSettings(Long walletId, Long customerId, Boolean activeForShopping, Boolean activeForWithdraw) {
        log.info("Updating wallet settings for ID: {} and customer: {} (evicting all wallet cache)", walletId, customerId);

        var wallet = walletRepository.findByIdAndCustomerId(walletId, customerId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + walletId + " for customer: " + customerId));

        if (activeForShopping != null) {
            wallet.setActiveForShopping(activeForShopping);
        }
        if (activeForWithdraw != null) {
            wallet.setActiveForWithdraw(activeForWithdraw);
        }

        var updatedWallet = walletRepository.save(wallet);
        log.info("Wallet settings updated successfully for ID: {}", walletId);

        return updatedWallet;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.WALLET_BALANCE_CACHE, key = "'canWithdraw:' + #walletId + ':' + #amount")
    public boolean canWithdraw(Long walletId, BigDecimal amount) {
        log.debug("Checking withdrawal eligibility for wallet: {} with amount: {} (cache miss)", walletId, amount);
        var wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + walletId));

        return wallet.getActiveForWithdraw() &&
               wallet.getUsableBalance().compareTo(amount) >= 0;
    }

    @Transactional(readOnly = true)
    public boolean canUsedForShopping(Long walletId) {
        var wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new IllegalArgumentException("Wallet not found with ID: " + walletId));

        return wallet.getActiveForShopping();
    }

    private WalletResponse mapToWalletResponse(Wallet wallet) {
        return WalletResponse.builder()
                .id(wallet.getId())
                .customerId(wallet.getCustomer().getId())
                .customerName(wallet.getCustomer().getName() + " " + wallet.getCustomer().getSurname())
                .walletName(wallet.getName())
                .currency(wallet.getCurrency())
                .activeForShopping(wallet.getActiveForShopping())
                .activeForWithdraw(wallet.getActiveForWithdraw())
                .balance(wallet.getBalance())
                .usableBalance(wallet.getUsableBalance())
                .createdAt(wallet.getCreatedAt())
                .updatedAt(wallet.getUpdatedAt())
                .build();
    }

    private void validateWalletCreation(CreateWalletRequest request, Customer customer) {
        if (request.getWalletName() == null || request.getWalletName().trim().isEmpty()) {
            throw new IllegalArgumentException("Wallet name cannot be null or empty");
        }

        if (request.getCurrency() == null) {
            throw new IllegalArgumentException("Currency cannot be null");
        }

        if (request.getActiveForShopping() == null) {
            throw new IllegalArgumentException("Active for shopping flag cannot be null");
        }

        if (request.getActiveForWithdraw() == null) {
            throw new IllegalArgumentException("Active for withdraw flag cannot be null");
        }

        // Check for duplicate wallet names per customer and currency
        var existingWallets = walletRepository.findByCustomerIdAndCurrency(customer.getId(), request.getCurrency());
        var duplicateName = existingWallets.stream()
                .anyMatch(w -> w.getName().equalsIgnoreCase(request.getWalletName().trim()));

        if (duplicateName) {
            throw new IllegalArgumentException("Wallet with name '" + request.getWalletName() +
                    "' already exists for this customer with currency " + request.getCurrency());
        }
    }

    @Transactional(readOnly = true)
    public boolean existsById(Long walletId) {
        return walletRepository.existsById(walletId);
    }

    private String getCurrentUsername() {
        try {
            return SecurityContextHolder.getContext().getAuthentication().getName();
        } catch (Exception e) {
            return "system";
        }
    }
}