package com.example.enterpriselearning.event;

import com.example.enterpriselearning.domain.ApplicationStatus;

public record ApplicationStatusChangedEvent(
        Long applicationId,
        String referenceNumber,
        String recipientEmail,
        ApplicationStatus status,
        String reason
) {
}

