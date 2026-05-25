package com.banking.controller;

import com.banking.dto.response.*;
import com.banking.service.AccountService;
import com.banking.service.TransactionService;
import com.banking.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer Authentication")
public class AdminController {

    private final UserService userService;
    private final AccountService accountService;
    private final TransactionService transactionService;

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<AdminStatsResponse>> getStats() {
        return ResponseEntity.ok(ApiResponse.success("Stats retrieved", userService.getAdminStats()));
    }

    // ---- User Management ----

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success("Users retrieved", userService.getAllUsers(pageable)));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getUser(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("User retrieved", userService.getUserById(id)));
    }

    @PatchMapping("/users/{id}/enable")
    public ResponseEntity<ApiResponse<UserResponse>> enableUser(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("User enabled", userService.toggleUserEnabled(id, true)));
    }

    @PatchMapping("/users/{id}/disable")
    public ResponseEntity<ApiResponse<UserResponse>> disableUser(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("User disabled", userService.toggleUserEnabled(id, false)));
    }

    // ---- Account Management ----

    @PatchMapping("/accounts/{accountNumber}/deactivate")
    public ResponseEntity<ApiResponse<AccountResponse>> adminDeactivateAccount(
            @PathVariable String accountNumber) {
        AccountResponse account = accountService.adminDeactivateAccount(accountNumber);
        return ResponseEntity.ok(ApiResponse.success("Account deactivated", account));
    }

    // ---- Transaction Monitoring ----

    @GetMapping("/transactions")
    public ResponseEntity<ApiResponse<PageResponse<TransactionResponse>>> getAllTransactions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success("Transactions retrieved",
                transactionService.getAllTransactions(pageable)));
    }

    // ---- Fraud Alerts ----

    @GetMapping("/fraud-alerts")
    public ResponseEntity<ApiResponse<PageResponse<FraudAlertResponse>>> getFraudAlerts(
            @RequestParam(defaultValue = "false") boolean unresolvedOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(ApiResponse.success("Fraud alerts retrieved",
                userService.getFraudAlerts(unresolvedOnly, pageable)));
    }

    @PatchMapping("/fraud-alerts/{id}/resolve")
    public ResponseEntity<ApiResponse<FraudAlertResponse>> resolveAlert(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails) {
        FraudAlertResponse alert = userService.resolveFraudAlert(id, userDetails.getUsername());
        return ResponseEntity.ok(ApiResponse.success("Alert resolved", alert));
    }
}
