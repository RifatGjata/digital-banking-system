package com.banking.service;

import com.banking.dto.request.CreateAccountRequest;
import com.banking.dto.response.AccountResponse;
import com.banking.entity.Account;
import com.banking.entity.User;
import com.banking.exception.ResourceNotFoundException;
import com.banking.exception.UnauthorizedAccessException;
import com.banking.repository.AccountRepository;
import com.banking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request, String userEmail) {
        User user = findUserByEmail(userEmail);

        String accountNumber = generateUniqueAccountNumber();

        Account account = Account.builder()
                .accountNumber(accountNumber)
                .accountType(request.getAccountType())
                .currency(request.getCurrency() != null ? request.getCurrency().toUpperCase() : "USD")
                .user(user)
                .build();

        account = accountRepository.save(account);
        log.info("Account {} created for user {}", accountNumber, userEmail);

        return AccountResponse.fromEntity(account);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getMyAccounts(String userEmail) {
        User user = findUserByEmail(userEmail);
        return accountRepository.findByUser(user).stream()
                .map(AccountResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(String accountNumber, String userEmail) {
        Account account = findAccountByNumber(accountNumber);
        assertOwnership(account, userEmail);
        return AccountResponse.fromEntity(account);
    }

    @Transactional
    public AccountResponse deactivateAccount(String accountNumber, String userEmail) {
        Account account = findAccountByNumber(accountNumber);
        assertOwnership(account, userEmail);

        account.setActive(false);
        account = accountRepository.save(account);
        log.info("Account {} deactivated by {}", accountNumber, userEmail);

        return AccountResponse.fromEntity(account);
    }

    @Transactional
    public AccountResponse adminDeactivateAccount(String accountNumber) {
        Account account = findAccountByNumber(accountNumber);
        account.setActive(false);
        account = accountRepository.save(account);
        log.info("Account {} deactivated by admin", accountNumber);
        return AccountResponse.fromEntity(account);
    }

    public Account findAccountByNumber(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountNumber));
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    private void assertOwnership(Account account, String userEmail) {
        if (!account.getUser().getEmail().equals(userEmail)) {
            throw new UnauthorizedAccessException("You do not have access to this account");
        }
    }

    private String generateUniqueAccountNumber() {
        String number;
        do {
            number = "ACC" + String.format("%010d", new Random().nextLong(10_000_000_000L));
        } while (accountRepository.existsByAccountNumber(number));
        return number;
    }
}
