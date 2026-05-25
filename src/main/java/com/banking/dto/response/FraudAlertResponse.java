package com.banking.dto.response;

import com.banking.entity.FraudAlert;
import com.banking.enums.AlertType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class FraudAlertResponse {

    private UUID id;
    private UUID transactionId;
    private String transactionReference;
    private UUID userId;
    private String userEmail;
    private AlertType alertType;
    private String description;
    private boolean resolved;
    private String resolvedBy;
    private LocalDateTime resolvedAt;
    private LocalDateTime createdAt;

    public static FraudAlertResponse fromEntity(FraudAlert alert) {
        return FraudAlertResponse.builder()
                .id(alert.getId())
                .transactionId(alert.getTransaction().getId())
                .transactionReference(alert.getTransaction().getTransactionReference())
                .userId(alert.getUser().getId())
                .userEmail(alert.getUser().getEmail())
                .alertType(alert.getAlertType())
                .description(alert.getDescription())
                .resolved(alert.isResolved())
                .resolvedBy(alert.getResolvedBy())
                .resolvedAt(alert.getResolvedAt())
                .createdAt(alert.getCreatedAt())
                .build();
    }
}
