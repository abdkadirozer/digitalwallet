package org.example.digitalwallet.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.dto.*;
import org.example.digitalwallet.enums.Currency;
import org.example.digitalwallet.service.WalletService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
@Slf4j
public class WalletController {

    private final WalletService walletService;

    @PostMapping
    @PreAuthorize("@authorizationService.canAccessCustomerData(#request.customerId)")
    public ResponseEntity<ApiResponse<WalletResponse>> createWallet(@Valid @RequestBody CreateWalletRequest request) {
        log.info("Creating wallet request for customer: {}", request.getCustomerId());

        try {
            var wallet = walletService.createWallet(request);
            var response = walletService.getWalletResponse(wallet.getId(), request.getCustomerId());

            var apiResponse = ApiResponse.success(response, "Wallet created successfully");
            return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);

        } catch (IllegalArgumentException e) {
            log.warn("Wallet creation failed: {}", e.getMessage());
            var errorResponse = ApiResponse.<WalletResponse>error(e.getMessage(), "/api/wallets");
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            log.error("Unexpected error during wallet creation", e);
            var errorResponse = ApiResponse.<WalletResponse>error("Internal server error", "/api/wallets");
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("@authorizationService.canAccessCustomerData(#customerId)")
    public ResponseEntity<ApiResponse<ListWalletsResponse>> getWalletsForCustomer(
        @PathVariable Long customerId,
        @RequestParam(required = false) Currency currency,
        @RequestParam(required = false) BigDecimal minBalance) {

        log.info("Getting wallets for customer: {}", customerId);

        try {
            var wallets = walletService.getWalletsForCustomer(customerId, currency, minBalance);

            var apiResponse = ApiResponse.success(wallets, "Wallets retrieved successfully");
            return ResponseEntity.ok(apiResponse);

        } catch (IllegalArgumentException e) {
            log.warn("Get wallets failed: {}", e.getMessage());
            var errorResponse =
                ApiResponse.<ListWalletsResponse>error(e.getMessage(), "/api/wallets/customer/" + customerId);
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            log.error("Unexpected error retrieving wallets", e);
            var errorResponse =
                ApiResponse.<ListWalletsResponse>error("Internal server error", "/api/wallets/customer/" + customerId);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/{walletId}/customer/{customerId}")
    @PreAuthorize("@authorizationService.canAccessCustomerData(#customerId)")
    public ResponseEntity<ApiResponse<WalletResponse>> getWallet(
        @PathVariable Long walletId,
        @PathVariable Long customerId) {

        log.info("Getting wallet: {} for customer: {}", walletId, customerId);

        try {
            var wallet = walletService.getWalletResponse(walletId, customerId);

            var apiResponse = ApiResponse.success(wallet, "Wallet retrieved successfully");
            return ResponseEntity.ok(apiResponse);

        } catch (IllegalArgumentException e) {
            log.warn("Get wallet failed: {}", e.getMessage());
            var errorResponse = ApiResponse.<WalletResponse>error(
                e.getMessage(),
                "/api/wallets/" + walletId + "/customer/" + customerId
            );
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            log.error("Unexpected error retrieving wallet", e);
            var errorResponse = ApiResponse.<WalletResponse>error(
                "Internal server error",
                "/api/wallets/" + walletId + "/customer/" + customerId
            );
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @PutMapping("/{walletId}/customer/{customerId}/settings")
    @PreAuthorize("@authorizationService.canAccessCustomerData(#customerId)")
    public ResponseEntity<ApiResponse<WalletResponse>> updateWalletSettings(
        @PathVariable Long walletId,
        @PathVariable Long customerId,
        @RequestParam(required = false) Boolean activeForShopping,
        @RequestParam(required = false) Boolean activeForWithdraw) {

        log.info("Updating wallet settings for wallet: {} and customer: {}", walletId, customerId);

        try {
            var wallet = walletService.updateWalletSettings(walletId, customerId, activeForShopping, activeForWithdraw);
            var response = walletService.getWalletResponse(wallet.getId(), customerId);

            var apiResponse = ApiResponse.success(response, "Wallet settings updated successfully");
            return ResponseEntity.ok(apiResponse);

        } catch (IllegalArgumentException e) {
            log.warn("Wallet settings update failed: {}", e.getMessage());
            var errorResponse = ApiResponse.<WalletResponse>error(
                e.getMessage(),
                "/api/wallets/" + walletId + "/customer/" + customerId + "/settings"
            );
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            log.error("Unexpected error updating wallet settings", e);
            var errorResponse = ApiResponse.<WalletResponse>error(
                "Internal server error",
                "/api/wallets/" + walletId + "/customer/" + customerId + "/settings"
            );
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

}