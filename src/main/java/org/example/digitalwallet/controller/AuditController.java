package org.example.digitalwallet.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.digitalwallet.dto.ApiResponse;
import org.example.digitalwallet.entity.AuditLog;
import org.example.digitalwallet.service.AuditService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/audit")
@RequiredArgsConstructor
@Slf4j
public class AuditController {

    private final AuditService auditService;

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("@authorizationService.canAccessCustomerData(#customerId) or @authorizationService.isEmployee()")
    public ResponseEntity<ApiResponse<List<AuditLog>>> getCustomerAuditTrail(
            @PathVariable Long customerId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {

        log.info("Getting audit trail for customer: {} from {} to {}", customerId, from, to);

        try {
            var auditTrail = auditService.getAuditTrailForCustomer(customerId, from, to);
            var apiResponse = ApiResponse.success(auditTrail, "Customer audit trail retrieved successfully");
            return ResponseEntity.ok(apiResponse);

        } catch (Exception e) {
            log.error("Failed to retrieve customer audit trail", e);
            var errorResponse = ApiResponse.<List<AuditLog>>error("Failed to retrieve audit trail",
                    "/api/audit/customer/" + customerId);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/wallet/{walletId}")
    @PreAuthorize("@authorizationService.canAccessWallet(#walletId) or @authorizationService.isEmployee()")
    public ResponseEntity<ApiResponse<List<AuditLog>>> getWalletAuditTrail(
            @PathVariable Long walletId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {

        log.info("Getting audit trail for wallet: {} from {} to {}", walletId, from, to);

        try {
            var auditTrail = auditService.getAuditTrailForWallet(walletId, from, to);
            var apiResponse = ApiResponse.success(auditTrail, "Wallet audit trail retrieved successfully");
            return ResponseEntity.ok(apiResponse);

        } catch (Exception e) {
            log.error("Failed to retrieve wallet audit trail", e);
            var errorResponse = ApiResponse.<List<AuditLog>>error("Failed to retrieve audit trail",
                    "/api/audit/wallet/" + walletId);
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/financial")
    @PreAuthorize("@authorizationService.isEmployee()")
    public ResponseEntity<ApiResponse<List<AuditLog>>> getFinancialAuditTrail(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {

        log.info("Getting financial audit trail from {} to {}", from, to);

        try {
            var auditTrail = auditService.getFinancialAuditTrail(from, to);
            var apiResponse = ApiResponse.success(auditTrail, "Financial audit trail retrieved successfully");
            return ResponseEntity.ok(apiResponse);

        } catch (Exception e) {
            log.error("Failed to retrieve financial audit trail", e);
            var errorResponse = ApiResponse.<List<AuditLog>>error("Failed to retrieve financial audit trail",
                    "/api/audit/financial");
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @PostMapping("/verify-integrity")
    @PreAuthorize("@authorizationService.isEmployee()")
    public ResponseEntity<ApiResponse<Boolean>> verifyAuditTrailIntegrity() {
        log.info("Verifying audit trail integrity");

        try {
            var isValid = auditService.verifyAuditTrailIntegrity();
            var message = isValid ? "Audit trail integrity verified successfully" : "Audit trail integrity verification failed";
            var apiResponse = ApiResponse.success(isValid, message);

            return ResponseEntity.ok(apiResponse);

        } catch (Exception e) {
            log.error("Failed to verify audit trail integrity", e);
            var errorResponse = ApiResponse.<Boolean>error("Failed to verify audit trail integrity",
                    "/api/audit/verify-integrity");
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/compliance-report")
    @PreAuthorize("@authorizationService.isEmployee()")
    public ResponseEntity<ApiResponse<List<AuditLog>>> generateComplianceReport(
            @RequestParam(required = false) String eventType,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {

        log.info("Generating compliance report for eventType: {} from {} to {}", eventType, from, to);

        try {
            var complianceReport = auditService.generateComplianceReport(eventType, from, to);
            var message = String.format("Compliance report generated successfully with %d entries", complianceReport.size());
            var apiResponse = ApiResponse.success(complianceReport, message);

            return ResponseEntity.ok(apiResponse);

        } catch (Exception e) {
            log.error("Failed to generate compliance report", e);
            var errorResponse = ApiResponse.<List<AuditLog>>error("Failed to generate compliance report",
                    "/api/audit/compliance-report");
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/statistics")
    @PreAuthorize("@authorizationService.isEmployee()")
    public ResponseEntity<ApiResponse<Long>> getAuditStatistics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {

        log.info("Getting audit statistics from {} to {}", from, to);

        try {
            var count = auditService.countAuditEntriesInPeriod(from, to);
            var message = String.format("Found %d audit entries in the specified period", count);
            var apiResponse = ApiResponse.success(count, message);

            return ResponseEntity.ok(apiResponse);

        } catch (Exception e) {
            log.error("Failed to get audit statistics", e);
            var errorResponse = ApiResponse.<Long>error("Failed to get audit statistics",
                    "/api/audit/statistics");
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
}