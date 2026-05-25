package com.banking.service;

import com.banking.dto.request.DepositRequest;
import com.banking.dto.request.TransferRequest;
import com.banking.dto.request.WithdrawRequest;
import com.banking.dto.response.PageResponse;
import com.banking.dto.response.TransactionResponse;
import com.banking.entity.Account;
import com.banking.entity.Transaction;
import com.banking.entity.User;
import com.banking.enums.TransactionStatus;
import com.banking.enums.TransactionType;
import com.banking.exception.AccountNotActiveException;
import com.banking.exception.InsufficientFundsException;
import com.banking.exception.ResourceNotFoundException;
import com.banking.exception.UnauthorizedAccessException;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import com.banking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final FraudDetectionService fraudDetectionService;

    @Transactional
    public TransactionResponse transfer(TransferRequest request, String userEmail) {
        User user = findUser(userEmail);
        Account fromAccount = findAccount(request.getFromAccountNumber());
        Account toAccount = findAccount(request.getToAccountNumber());

        assertOwnership(fromAccount, user);
        assertActive(fromAccount, "Source account is not active");
        assertActive(toAccount, "Destination account is not active");
        assertSufficientFunds(fromAccount, request.getAmount());

        if (request.getFromAccountNumber().equals(request.getToAccountNumber())) {
            throw new IllegalArgumentException("Cannot transfer to the same account");
        }

        fromAccount.setBalance(fromAccount.getBalance().subtract(request.getAmount()));
        toAccount.setBalance(toAccount.getBalance().add(request.getAmount()));

        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);

        Transaction transaction = saveTransaction(
                fromAccount, toAccount, request.getAmount(),
                TransactionType.TRANSFER, request.getDescription()
        );

        log.info("Transfer: {} -> {} | amount={} | ref={}",
                fromAccount.getAccountNumber(), toAccount.getAccountNumber(),
                request.getAmount(), transaction.getTransactionReference());

        fraudDetectionService.analyze(transaction);
        return TransactionResponse.fromEntity(transaction);
    }

    @Transactional
    public TransactionResponse deposit(DepositRequest request, String userEmail) {
        User user = findUser(userEmail);
        Account account = findAccount(request.getAccountNumber());

        assertOwnership(account, user);
        assertActive(account, "Account is not active");

        account.setBalance(account.getBalance().add(request.getAmount()));
        accountRepository.save(account);

        Transaction transaction = saveTransaction(
                null, account, request.getAmount(),
                TransactionType.DEPOSIT, request.getDescription()
        );

        log.info("Deposit: {} | amount={} | ref={}",
                account.getAccountNumber(), request.getAmount(), transaction.getTransactionReference());

        fraudDetectionService.analyze(transaction);
        return TransactionResponse.fromEntity(transaction);
    }

    @Transactional
    public TransactionResponse withdraw(WithdrawRequest request, String userEmail) {
        User user = findUser(userEmail);
        Account account = findAccount(request.getAccountNumber());

        assertOwnership(account, user);
        assertActive(account, "Account is not active");
        assertSufficientFunds(account, request.getAmount());

        account.setBalance(account.getBalance().subtract(request.getAmount()));
        accountRepository.save(account);

        Transaction transaction = saveTransaction(
                account, null, request.getAmount(),
                TransactionType.WITHDRAWAL, request.getDescription()
        );

        log.info("Withdrawal: {} | amount={} | ref={}",
                account.getAccountNumber(), request.getAmount(), transaction.getTransactionReference());

        fraudDetectionService.analyze(transaction);
        return TransactionResponse.fromEntity(transaction);
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> getAccountTransactions(String accountNumber, String userEmail, Pageable pageable) {
        User user = findUser(userEmail);
        Account account = findAccount(accountNumber);
        assertOwnership(account, user);

        Page<Transaction> page = transactionRepository.findByAccount(account, pageable);
        return PageResponse.of(page, TransactionResponse::fromEntity);
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransaction(String reference, String userEmail) {
        Transaction tx = transactionRepository.findByTransactionReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found: " + reference));

        User user = findUser(userEmail);
        boolean isOwner = (tx.getFromAccount() != null && tx.getFromAccount().getUser().getId().equals(user.getId()))
                || (tx.getToAccount() != null && tx.getToAccount().getUser().getId().equals(user.getId()));

        if (!isOwner) {
            throw new UnauthorizedAccessException("Access denied to this transaction");
        }

        return TransactionResponse.fromEntity(tx);
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> getAllTransactions(Pageable pageable) {
        Page<Transaction> page = transactionRepository.findAllByOrderByCreatedAtDesc(pageable);
        return PageResponse.of(page, TransactionResponse::fromEntity);
    }

    private Transaction saveTransaction(Account from, Account to, BigDecimal amount,
                                         TransactionType type, String description) {
        Transaction tx = Transaction.builder()
                .transactionReference(UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase())
                .fromAccount(from)
                .toAccount(to)
                .amount(amount)
                .type(type)
                .status(TransactionStatus.COMPLETED)
                .description(description)
                .build();
        return transactionRepository.save(tx);
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private Account findAccount(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountNumber));
    }

    private void assertOwnership(Account account, User user) {
        if (!account.getUser().getId().equals(user.getId())) {
            throw new UnauthorizedAccessException("You do not own account: " + account.getAccountNumber());
        }
    }

    private void assertActive(Account account, String message) {
        if (!account.isActive()) {
            throw new AccountNotActiveException(message);
        }
    }

    private void assertSufficientFunds(Account account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(
                String.format("Insufficient funds. Balance: $%.2f, Required: $%.2f",
                        account.getBalance(), amount)
            );
        }
    }
}
