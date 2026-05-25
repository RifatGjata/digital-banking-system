package com.banking.repository;

import com.banking.entity.Account;
import com.banking.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID> {

    Optional<Account> findByAccountNumber(String accountNumber);

    List<Account> findByUser(User user);

    List<Account> findByUserAndActiveTrue(User user);

    boolean existsByAccountNumber(String accountNumber);

    @Query("SELECT COALESCE(SUM(a.balance), 0) FROM Account a")
    BigDecimal sumAllBalances();

    @Query("SELECT COUNT(a) FROM Account a WHERE a.active = true")
    long countActiveAccounts();

    @Query("SELECT a FROM Account a WHERE a.user.id = :userId AND a.accountNumber = :accountNumber")
    Optional<Account> findByUserIdAndAccountNumber(@Param("userId") UUID userId,
                                                    @Param("accountNumber") String accountNumber);
}
