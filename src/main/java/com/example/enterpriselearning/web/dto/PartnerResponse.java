package com.example.enterpriselearning.web.dto;

import java.time.Instant;

public record PartnerResponse(
        Long id,
        String externalId,
        String name,
        String technicalEmail,
        String supportEmail,
        Integer maxConnections,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}

