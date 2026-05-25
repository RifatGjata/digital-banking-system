package com.banking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class AdminStatsResponse {

    private long totalUsers;
    private long totalAccounts;
    private long activeAccounts;
    private long totalTransactions;
    private long completedTransactions;
    private long pendingFraudAlerts;
    private BigDecimal totalTransactionVolume;
    private BigDecimal totalBalanceOnPlatform;
}
