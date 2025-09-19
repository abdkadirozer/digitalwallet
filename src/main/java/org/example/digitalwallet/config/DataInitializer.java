package org.example.digitalwallet.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.dto.CreateWalletRequest;
import org.example.digitalwallet.entity.Customer;
import org.example.digitalwallet.entity.User;
import org.example.digitalwallet.enums.Currency;
import org.example.digitalwallet.enums.Role;
import org.example.digitalwallet.repository.CustomerRepository;
import org.example.digitalwallet.repository.UserRepository;
import org.example.digitalwallet.service.CustomerService;
import org.example.digitalwallet.service.WalletService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements ApplicationRunner {

    private final CustomerService customerService;
    private final WalletService walletService;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (userRepository.count() == 0) {
            initializeTestData();
        }
        log.info("Application started successfully - test data initialized");
    }

    private void initializeTestData() {
        // Create Employee User
        var employee = User.builder()
                .username("employee")
                .password(passwordEncoder.encode("password"))
                .role(Role.EMPLOYEE)
                .build();
        userRepository.save(employee);

        // Create Customer User 1
        var customerUser1 = User.builder()
                .username("customer1")
                .password(passwordEncoder.encode("password"))
                .role(Role.CUSTOMER)
                .build();

        var customer1 = Customer.builder()
                .name("John")
                .surname("Doe")
                .tckn("12345678901")
                .user(customerUser1)
                .build();

        customerUser1.setCustomer(customer1);
        userRepository.save(customerUser1);

        // Create Customer User 2
        var customerUser2 = User.builder()
                .username("customer2")
                .password(passwordEncoder.encode("password"))
                .role(Role.CUSTOMER)
                .build();

        var customer2 = Customer.builder()
                .name("Jane")
                .surname("Smith")
                .tckn("12345678902")
                .user(customerUser2)
                .build();

        customerUser2.setCustomer(customer2);
        userRepository.save(customerUser2);

        log.info("Created test users:");
        log.info("- Employee: username='employee', password='password'");
        log.info("- Customer1: username='customer1', password='password' (John Doe)");
        log.info("- Customer2: username='customer2', password='password' (Jane Smith)");
    }
}