package com.example.enterpriselearning.integration.dto;

public record PartnerRiskResponse(
        boolean approved,
        String reason
) {
}

