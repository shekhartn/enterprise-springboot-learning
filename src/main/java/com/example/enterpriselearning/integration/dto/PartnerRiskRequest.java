package com.example.enterpriselearning.integration.dto;

public record PartnerRiskRequest(
        String externalId,
        String referenceNumber,
        Integer priority
) {
}

