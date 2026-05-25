package com.banking.service;

import com.banking.dto.request.UpdateProfileRequest;
import com.banking.dto.response.AdminStatsResponse;
import com.banking.dto.response.FraudAlertResponse;
import com.banking.dto.response.PageResponse;
import com.banking.dto.response.UserResponse;
import com.banking.entity.FraudAlert;
import com.banking.entity.User;
import com.banking.exception.DuplicateResourceException;
import com.banking.exception.ResourceNotFoundException;
import com.banking.repository.AccountRepository;
import com.banking.repository.FraudAlertRepository;
import com.banking.repository.TransactionRepository;
import com.banking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final FraudAlertRepository fraudAlertRepository;

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {
        return UserResponse.fromEntity(findByEmail(email));
    }

    @Transactional
    public UserResponse updateProfile(String email, UpdateProfileRequest request) {
        User user = findByEmail(email);

        if (request.getFirstName() != null) user.setFirstName(request.getFirstName());
        if (request.getLastName() != null) user.setLastName(request.getLastName());
        if (request.getPhoneNumber() != null) {
            if (userRepository.existsByPhoneNumber(request.getPhoneNumber()) &&
                    !request.getPhoneNumber().equals(user.getPhoneNumber())) {
                throw new DuplicateResourceException("Phone number already in use");
            }
            user.setPhoneNumber(request.getPhoneNumber());
        }

        user = userRepository.save(user);
        log.info("Profile updated for: {}", email);
        return UserResponse.fromEntity(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> getAllUsers(Pageable pageable) {
        Page<User> page = userRepository.findAll(pageable);
        return PageResponse.of(page, UserResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        return UserResponse.fromEntity(user);
    }

    @Transactional
    public UserResponse toggleUserEnabled(UUID id, boolean enabled) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        user.setEnabled(enabled);
        user = userRepository.save(user);
        log.info("User {} {}", user.getEmail(), enabled ? "enabled" : "disabled");
        return UserResponse.fromEntity(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<FraudAlertResponse> getFraudAlerts(boolean unresolvedOnly, Pageable pageable) {
        Page<FraudAlert> page = unresolvedOnly
                ? fraudAlertRepository.findByResolvedFalseOrderByCreatedAtDesc(pageable)
                : fraudAlertRepository.findAllByOrderByCreatedAtDesc(pageable);
        return PageResponse.of(page, FraudAlertResponse::fromEntity);
    }

    @Transactional
    public FraudAlertResponse resolveFraudAlert(UUID alertId, String resolvedByEmail) {
        FraudAlert alert = fraudAlertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Fraud alert not found: " + alertId));

        alert.setResolved(true);
        alert.setResolvedBy(resolvedByEmail);
        alert.setResolvedAt(LocalDateTime.now());
        alert = fraudAlertRepository.save(alert);

        log.info("Fraud alert {} resolved by {}", alertId, resolvedByEmail);
        return FraudAlertResponse.fromEntity(alert);
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse getAdminStats() {
        return AdminStatsResponse.builder()
                .totalUsers(userRepository.count())
                .totalAccounts(accountRepository.count())
                .activeAccounts(accountRepository.countActiveAccounts())
                .totalTransactions(transactionRepository.count())
                .completedTransactions(transactionRepository.countByStatus(
                        com.banking.enums.TransactionStatus.COMPLETED))
                .pendingFraudAlerts(fraudAlertRepository.countByResolvedFalse())
                .totalTransactionVolume(transactionRepository.sumCompletedTransactionVolume())
                .totalBalanceOnPlatform(accountRepository.sumAllBalances())
                .build();
    }

    private User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }
}
