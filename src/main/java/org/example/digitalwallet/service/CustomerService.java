package org.example.digitalwallet.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.config.CacheConfig;
import org.example.digitalwallet.dto.CustomerResponse;
import org.example.digitalwallet.entity.Customer;
import org.example.digitalwallet.repository.CustomerRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class CustomerService {

    private final CustomerRepository customerRepository;

    private static final Pattern TCKN_PATTERN = Pattern.compile("^[1-9][0-9]{10}$");

    public Customer createCustomer(String name, String surname, String tckn) {
        log.info("Creating customer with TCKN: {}", tckn);

        validateTckn(tckn);

        if (customerRepository.existsByTckn(tckn)) {
            throw new IllegalArgumentException("Customer with TCKN " + tckn + " already exists");
        }

        var customer = Customer.builder()
                .name(name.trim())
                .surname(surname.trim())
                .tckn(tckn)
                .build();

        var savedCustomer = customerRepository.save(customer);
        log.info("Customer created successfully with ID: {}", savedCustomer.getId());

        return savedCustomer;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.CUSTOMER_CACHE, key = "#customerId", unless = "#result.isEmpty()")
    public Optional<Customer> findById(Long customerId) {
        log.debug("Finding customer by ID: {} (cache miss)", customerId);
        return customerRepository.findById(customerId);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = CacheConfig.CUSTOMER_CACHE, key = "'tckn:' + #tckn", unless = "#result.isEmpty()")
    public Optional<Customer> findByTckn(String tckn) {
        log.debug("Finding customer by TCKN: {} (cache miss)", tckn);
        return customerRepository.findByTckn(tckn);
    }

    @Transactional(readOnly = true)
    public List<Customer> findAll() {
        log.debug("Finding all customers");
        return customerRepository.findAll();
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerResponse(Long customerId) {
        log.debug("Getting customer response for ID: {}", customerId);

        var customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found with ID: " + customerId));

        return CustomerResponse.builder()
                .id(customer.getId())
                .name(customer.getName())
                .surname(customer.getSurname())
                .tckn(customer.getTckn())
                .totalWallets(customer.getWallets() != null ? customer.getWallets().size() : 0)
                .build();
    }

    @CacheEvict(value = CacheConfig.CUSTOMER_CACHE, key = "#customerId")
    public Customer updateCustomer(Long customerId, String name, String surname) {
        log.info("Updating customer with ID: {} (evicting cache)", customerId);

        var customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Customer not found with ID: " + customerId));

        if (name != null && !name.trim().isEmpty()) {
            customer.setName(name.trim());
        }
        if (surname != null && !surname.trim().isEmpty()) {
            customer.setSurname(surname.trim());
        }

        var updatedCustomer = customerRepository.save(customer);
        log.info("Customer updated successfully with ID: {}", updatedCustomer.getId());

        return updatedCustomer;
    }

    private void validateTckn(String tckn) {
        if (tckn == null || tckn.trim().isEmpty()) {
            throw new IllegalArgumentException("TCKN cannot be null or empty");
        }

        if (!TCKN_PATTERN.matcher(tckn).matches()) {
            throw new IllegalArgumentException("Invalid TCKN format. TCKN must be 11 digits and cannot start with 0");
        }

        // Advanced TCKN validation algorithm
        if (!isValidTcknChecksum(tckn)) {
            throw new IllegalArgumentException("Invalid TCKN checksum");
        }
    }

    private boolean isValidTcknChecksum(String tckn) {
        try {
            var digits = tckn.chars().map(c -> c - '0').toArray();

            // Calculate checksum for 10th digit
            var oddSum = digits[0] + digits[2] + digits[4] + digits[6] + digits[8];
            var evenSum = digits[1] + digits[3] + digits[5] + digits[7];
            var tenthDigit = ((oddSum * 7) - evenSum) % 10;

            if (tenthDigit != digits[9]) {
                return false;
            }

            // Calculate checksum for 11th digit
            var totalSum = 0;
            for (int i = 0; i < 10; i++) {
                totalSum += digits[i];
            }
            var eleventhDigit = totalSum % 10;

            return eleventhDigit == digits[10];
        } catch (Exception e) {
            log.warn("Error validating TCKN checksum: {}", e.getMessage());
            return false;
        }
    }

    @Transactional(readOnly = true)
    public boolean existsById(Long customerId) {
        return customerRepository.existsById(customerId);
    }

    @Transactional(readOnly = true)
    public boolean existsByTckn(String tckn) {
        return customerRepository.existsByTckn(tckn);
    }
}