package com.banking.repository;

import com.banking.entity.FraudAlert;
import com.banking.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface FraudAlertRepository extends JpaRepository<FraudAlert, UUID> {

    Page<FraudAlert> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<FraudAlert> findByResolvedFalseOrderByCreatedAtDesc(Pageable pageable);

    List<FraudAlert> findByUser(User user);

    long countByResolvedFalse();
}
