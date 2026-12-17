package com.example.enterpriselearning.web.dto;

import com.example.enterpriselearning.domain.ApplicationStatus;

import java.time.Instant;

public record IntegrationApplicationResponse(
        Long id,
        Long partnerId,
        String referenceNumber,
        String contactName,
        String contactEmail,
        Integer priority,
        ApplicationStatus status,
        String decisionReason,
        Instant submittedAt,
        Instant statusUpdatedAt
) {
}

