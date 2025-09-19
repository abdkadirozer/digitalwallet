package org.example.digitalwallet.service;

import lombok.RequiredArgsConstructor;
import org.example.digitalwallet.entity.User;
import org.example.digitalwallet.enums.Role;
import org.example.digitalwallet.repository.WalletRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthorizationService {

    private final WalletRepository walletRepository;

    public boolean canAccessCustomerData(Long customerId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }

        User user = (User) auth.getPrincipal();

        // Employees can access all customer data
        if (user.getRole() == Role.EMPLOYEE) {
            return true;
        }

        // Customers can only access their own data
        if (user.getRole() == Role.CUSTOMER && user.getCustomer() != null) {
            return user.getCustomer().getId().equals(customerId);
        }

        return false;
    }

    public boolean isEmployee() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }

        User user = (User) auth.getPrincipal();
        return user.getRole() == Role.EMPLOYEE;
    }

    public Long getCurrentCustomerId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }

        User user = (User) auth.getPrincipal();
        return user.getCustomer() != null ? user.getCustomer().getId() : null;
    }

    public boolean canAccessWallet(Long walletId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated()) {
            return false;
        }

        User user = (User) auth.getPrincipal();

        // Employees can access all wallets
        if (user.getRole() == Role.EMPLOYEE) {
            return true;
        }

        // Customers can only access their own wallets
        if (user.getRole() == Role.CUSTOMER && user.getCustomer() != null) {
            var wallet = walletRepository.findById(walletId);
            return wallet.isPresent() && wallet.get().getCustomer().getId().equals(user.getCustomer().getId());
        }

        return false;
    }

}