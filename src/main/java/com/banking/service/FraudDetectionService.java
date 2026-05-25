package com.banking.service;

import com.banking.entity.FraudAlert;
import com.banking.entity.Transaction;
import com.banking.entity.User;
import com.banking.enums.AlertType;
import com.banking.enums.TransactionType;
import com.banking.repository.FraudAlertRepository;
import com.banking.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class FraudDetectionService {

    private final TransactionRepository transactionRepository;
    private final FraudAlertRepository fraudAlertRepository;

    @Value("${fraud.detection.large-transaction-threshold:10000.00}")
    private BigDecimal largeTransactionThreshold;

    @Value("${fraud.detection.rapid-transaction-count:5}")
    private int rapidTransactionCount;

    @Value("${fraud.detection.rapid-transaction-window-minutes:60}")
    private int rapidTransactionWindowMinutes;

    @Value("${fraud.detection.repeated-recipient-count:3}")
    private int repeatedRecipientCount;

    @Value("${fraud.detection.repeated-recipient-window-hours:24}")
    private int repeatedRecipientWindowHours;

    @Transactional
    public void analyze(Transaction transaction) {
        checkLargeTransaction(transaction);
        if (transaction.getFromAccount() != null) {
            checkRapidTransactions(transaction);
        }
        if (transaction.getType() == TransactionType.TRANSFER) {
            checkRepeatedRecipient(transaction);
        }
    }

    private void checkLargeTransaction(Transaction transaction) {
        if (transaction.getAmount().compareTo(largeTransactionThreshold) >= 0) {
            User user = resolveUser(transaction);
            String desc = String.format(
                "Large %s of $%.2f detected (threshold: $%.2f)",
                transaction.getType().name().toLowerCase(),
                transaction.getAmount(),
                largeTransactionThreshold
            );
            saveAlert(transaction, user, AlertType.LARGE_TRANSACTION, desc);
            log.warn("FRAUD ALERT [LARGE_TRANSACTION]: ref={} amount={}", transaction.getTransactionReference(), transaction.getAmount());
        }
    }

    private void checkRapidTransactions(Transaction transaction) {
        LocalDateTime windowStart = LocalDateTime.now().minusMinutes(rapidTransactionWindowMinutes);
        long recentCount = transactionRepository.countRecentOutgoingTransactions(
                transaction.getFromAccount(), windowStart
        );

        if (recentCount >= rapidTransactionCount) {
            User user = transaction.getFromAccount().getUser();
            String desc = String.format(
                "%d outgoing transactions from account %s in the last %d minutes",
                recentCount,
                transaction.getFromAccount().getAccountNumber(),
                rapidTransactionWindowMinutes
            );
            saveAlert(transaction, user, AlertType.RAPID_TRANSACTIONS, desc);
            log.warn("FRAUD ALERT [RAPID_TRANSACTIONS]: ref={} count={}", transaction.getTransactionReference(), recentCount);
        }
    }

    private void checkRepeatedRecipient(Transaction transaction) {
        if (transaction.getFromAccount() == null || transaction.getToAccount() == null) return;

        LocalDateTime windowStart = LocalDateTime.now().minusHours(repeatedRecipientWindowHours);
        long count = transactionRepository.countTransactionsBetweenAccounts(
                transaction.getFromAccount(), transaction.getToAccount(), windowStart
        );

        if (count >= repeatedRecipientCount) {
            User user = transaction.getFromAccount().getUser();
            String desc = String.format(
                "%d transfers to account %s in the last %d hours",
                count,
                transaction.getToAccount().getAccountNumber(),
                repeatedRecipientWindowHours
            );
            saveAlert(transaction, user, AlertType.REPEATED_RECIPIENT, desc);
            log.warn("FRAUD ALERT [REPEATED_RECIPIENT]: ref={} toAccount={}", transaction.getTransactionReference(), transaction.getToAccount().getAccountNumber());
        }
    }

    private void saveAlert(Transaction transaction, User user, AlertType alertType, String description) {
        FraudAlert alert = FraudAlert.builder()
                .transaction(transaction)
                .user(user)
                .alertType(alertType)
                .description(description)
                .build();
        fraudAlertRepository.save(alert);
    }

    private User resolveUser(Transaction transaction) {
        if (transaction.getFromAccount() != null) {
            return transaction.getFromAccount().getUser();
        }
        return transaction.getToAccount().getUser();
    }
}
