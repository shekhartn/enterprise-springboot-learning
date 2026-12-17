package com.example.enterpriselearning.testutil;

import com.example.enterpriselearning.domain.ApplicationStatus;
import com.example.enterpriselearning.domain.IntegrationApplication;
import com.example.enterpriselearning.domain.Partner;

import java.time.Instant;

public final class TestDataFactory {

    private TestDataFactory() {
    }

    public static Partner partner() {
        Instant now = Instant.now();
        return Partner.builder()
                .id(1L)
                .externalId("PARTNER-100")
                .name("Partner Inc")
                .technicalEmail("tech@partner.test")
                .supportEmail("support@partner.test")
                .maxConnections(20)
                .active(true)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    public static IntegrationApplication application(Partner partner) {
        Instant now = Instant.now();
        return IntegrationApplication.builder()
                .id(99L)
                .partner(partner)
                .referenceNumber("APP-99")
                .contactName("Jane Smith")
                .contactEmail("jane@partner.test")
                .priority(3)
                .status(ApplicationStatus.SUBMITTED)
                .submittedAt(now)
                .statusUpdatedAt(now)
                .build();
    }
}

