package com.banking.service;

import com.banking.dto.request.TransferRequest;
import com.banking.dto.response.TransactionResponse;
import com.banking.entity.Account;
import com.banking.entity.Transaction;
import com.banking.entity.User;
import com.banking.enums.AccountType;
import com.banking.enums.Role;
import com.banking.enums.TransactionStatus;
import com.banking.enums.TransactionType;
import com.banking.exception.InsufficientFundsException;
import com.banking.exception.UnauthorizedAccessException;
import com.banking.repository.AccountRepository;
import com.banking.repository.TransactionRepository;
import com.banking.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private UserRepository userRepository;
    @Mock private FraudDetectionService fraudDetectionService;

    @InjectMocks
    private TransactionService transactionService;

    private User sender;
    private User receiver;
    private Account senderAccount;
    private Account receiverAccount;

    @BeforeEach
    void setUp() {
        sender = User.builder()
                .id(UUID.randomUUID())
                .email("sender@test.com")
                .role(Role.USER)
                .build();

        receiver = User.builder()
                .id(UUID.randomUUID())
                .email("receiver@test.com")
                .role(Role.USER)
                .build();

        senderAccount = Account.builder()
                .id(UUID.randomUUID())
                .accountNumber("ACC0000000001")
                .accountType(AccountType.CHECKING)
                .balance(new BigDecimal("1000.00"))
                .active(true)
                .user(sender)
                .build();

        receiverAccount = Account.builder()
                .id(UUID.randomUUID())
                .accountNumber("ACC0000000002")
                .accountType(AccountType.CHECKING)
                .balance(new BigDecimal("500.00"))
                .active(true)
                .user(receiver)
                .build();
    }

    @Test
    void transfer_success_updatesBalances() {
        TransferRequest request = new TransferRequest();
        request.setFromAccountNumber("ACC0000000001");
        request.setToAccountNumber("ACC0000000002");
        request.setAmount(new BigDecimal("200.00"));
        request.setDescription("Test transfer");

        when(userRepository.findByEmail("sender@test.com")).thenReturn(Optional.of(sender));
        when(accountRepository.findByAccountNumber("ACC0000000001")).thenReturn(Optional.of(senderAccount));
        when(accountRepository.findByAccountNumber("ACC0000000002")).thenReturn(Optional.of(receiverAccount));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse result = transactionService.transfer(request, "sender@test.com");

        assertThat(result.getType()).isEqualTo(TransactionType.TRANSFER);
        assertThat(result.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        assertThat(result.getAmount()).isEqualByComparingTo("200.00");
        assertThat(senderAccount.getBalance()).isEqualByComparingTo("800.00");
        assertThat(receiverAccount.getBalance()).isEqualByComparingTo("700.00");

        verify(accountRepository, times(2)).save(any(Account.class));
        verify(fraudDetectionService).analyze(any(Transaction.class));
    }

    @Test
    void transfer_insufficientFunds_throwsException() {
        TransferRequest request = new TransferRequest();
        request.setFromAccountNumber("ACC0000000001");
        request.setToAccountNumber("ACC0000000002");
        request.setAmount(new BigDecimal("5000.00"));

        when(userRepository.findByEmail("sender@test.com")).thenReturn(Optional.of(sender));
        when(accountRepository.findByAccountNumber("ACC0000000001")).thenReturn(Optional.of(senderAccount));
        when(accountRepository.findByAccountNumber("ACC0000000002")).thenReturn(Optional.of(receiverAccount));

        assertThatThrownBy(() -> transactionService.transfer(request, "sender@test.com"))
                .isInstanceOf(InsufficientFundsException.class)
                .hasMessageContaining("Insufficient funds");
    }

    @Test
    void transfer_notOwner_throwsException() {
        TransferRequest request = new TransferRequest();
        request.setFromAccountNumber("ACC0000000001");
        request.setToAccountNumber("ACC0000000002");
        request.setAmount(new BigDecimal("100.00"));

        when(userRepository.findByEmail("receiver@test.com")).thenReturn(Optional.of(receiver));
        when(accountRepository.findByAccountNumber("ACC0000000001")).thenReturn(Optional.of(senderAccount));
        when(accountRepository.findByAccountNumber("ACC0000000002")).thenReturn(Optional.of(receiverAccount));

        assertThatThrownBy(() -> transactionService.transfer(request, "receiver@test.com"))
                .isInstanceOf(UnauthorizedAccessException.class);
    }
}
