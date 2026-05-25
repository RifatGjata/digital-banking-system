package com.banking.config;

import com.banking.entity.Account;
import com.banking.entity.Transaction;
import com.banking.entity.User;
import com.banking.enums.AccountType;
import com.banking.enums.Role;
import com.banking.enums.TransactionStatus;
import com.banking.enums.TransactionType;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import com.banking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) return;

        userRepository.save(User.builder()
                .firstName("System").lastName("Admin")
                .email("admin@banking.com")
                .password(passwordEncoder.encode("Admin@123"))
                .phoneNumber("+10000000000")
                .role(Role.ADMIN).build());

        User john = userRepository.save(User.builder()
                .firstName("John").lastName("Doe")
                .email("john.doe@banking.com")
                .password(passwordEncoder.encode("User@123"))
                .phoneNumber("+12025550101")
                .role(Role.USER).build());

        User jane = userRepository.save(User.builder()
                .firstName("Jane").lastName("Smith")
                .email("jane.smith@banking.com")
                .password(passwordEncoder.encode("User@123"))
                .phoneNumber("+12025550102")
                .role(Role.USER).build());

        Account johnChecking = accountRepository.save(Account.builder()
                .accountNumber("ACC1000000001").accountType(AccountType.CHECKING)
                .balance(new BigDecimal("4250.75")).currency("USD").user(john).build());

        Account johnSavings = accountRepository.save(Account.builder()
                .accountNumber("ACC1000000002").accountType(AccountType.SAVINGS)
                .balance(new BigDecimal("11800.00")).currency("USD").user(john).build());

        Account janeChecking = accountRepository.save(Account.builder()
                .accountNumber("ACC1000000003").accountType(AccountType.CHECKING)
                .balance(new BigDecimal("3150.50")).currency("USD").user(jane).build());

        saveTx("TXN-SEED0-00001", null, johnChecking, "5000", TransactionType.DEPOSIT, "Account opening deposit");
        saveTx("TXN-SEED0-00002", null, johnSavings, "12000", TransactionType.DEPOSIT, "Initial savings transfer");
        saveTx("TXN-SEED0-00003", null, janeChecking, "4000", TransactionType.DEPOSIT, "Account opening deposit");
        saveTx("TXN-SEED0-00004", johnChecking, janeChecking, "500", TransactionType.TRANSFER, "Rent contribution");
        saveTx("TXN-SEED0-00005", johnChecking, null, "200", TransactionType.WITHDRAWAL, "ATM withdrawal");
        saveTx("TXN-SEED0-00006", janeChecking, johnChecking, "1200", TransactionType.TRANSFER, "Loan repayment");
        saveTx("TXN-SEED0-00007", null, johnChecking, "2500", TransactionType.DEPOSIT, "Salary — May 2026");
        saveTx("TXN-SEED0-00008", johnChecking, null, "1750", TransactionType.WITHDRAWAL, "Rent payment");
        saveTx("TXN-SEED0-00009", johnChecking, janeChecking, "300", TransactionType.TRANSFER, "Dinner split");
        saveTx("TXN-SEED0-00010", johnSavings, johnChecking, "250", TransactionType.TRANSFER, "Transfer to checking");

        log.info("Seed data created — admin@banking.com / Admin@123 | john.doe@banking.com / User@123 | jane.smith@banking.com / User@123");
    }

    private void saveTx(String ref, Account from, Account to, String amount,
                        TransactionType type, String desc) {
        transactionRepository.save(Transaction.builder()
                .transactionReference(ref)
                .fromAccount(from).toAccount(to)
                .amount(new BigDecimal(amount))
                .type(type).status(TransactionStatus.COMPLETED)
                .description(desc).build());
    }
}
