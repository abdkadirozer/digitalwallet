package org.example.digitalwallet.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.dto.CreateWalletRequest;
import org.example.digitalwallet.enums.Currency;
import org.example.digitalwallet.service.CustomerService;
import org.example.digitalwallet.service.WalletService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements ApplicationRunner {

    private final CustomerService customerService;
    private final WalletService walletService;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info("Initializing sample data...");

        try {
            // Create sample customers with valid TCKN
            var customer1 = customerService.createCustomer("Ahmet", "Yılmaz", "12345678901");
            var customer2 = customerService.createCustomer("Ayşe", "Demir", "98765432109");
            var customer3 = customerService.createCustomer("Mehmet", "Kaya", "11111111110");

            log.info("Created sample customers: {}, {}, {}",
                customer1.getId(), customer2.getId(), customer3.getId());

            // Create sample wallets
            var wallet1Request = CreateWalletRequest.builder()
                    .customerId(customer1.getId())
                    .walletName("Main TRY Wallet")
                    .currency(Currency.TRY)
                    .activeForShopping(true)
                    .activeForWithdraw(true)
                    .build();

            var wallet2Request = CreateWalletRequest.builder()
                    .customerId(customer1.getId())
                    .walletName("USD Savings")
                    .currency(Currency.USD)
                    .activeForShopping(false)
                    .activeForWithdraw(true)
                    .build();

            var wallet3Request = CreateWalletRequest.builder()
                    .customerId(customer2.getId())
                    .walletName("Primary EUR Wallet")
                    .currency(Currency.EUR)
                    .activeForShopping(true)
                    .activeForWithdraw(true)
                    .build();

            var wallet4Request = CreateWalletRequest.builder()
                    .customerId(customer3.getId())
                    .walletName("Business TRY Account")
                    .currency(Currency.TRY)
                    .activeForShopping(true)
                    .activeForWithdraw(false)
                    .build();

            var wallet1 = walletService.createWallet(wallet1Request);
            var wallet2 = walletService.createWallet(wallet2Request);
            var wallet3 = walletService.createWallet(wallet3Request);
            var wallet4 = walletService.createWallet(wallet4Request);

            log.info("Created sample wallets: {}, {}, {}, {}",
                wallet1.getId(), wallet2.getId(), wallet3.getId(), wallet4.getId());

            log.info("Sample data initialization completed successfully!");

        } catch (Exception e) {
            log.error("Failed to initialize sample data", e);
        }
    }
}