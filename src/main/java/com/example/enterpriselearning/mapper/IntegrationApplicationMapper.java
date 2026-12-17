package com.example.enterpriselearning.mapper;

import com.example.enterpriselearning.domain.ApplicationStatus;
import com.example.enterpriselearning.domain.IntegrationApplication;
import com.example.enterpriselearning.domain.Partner;
import com.example.enterpriselearning.web.dto.IntegrationApplicationCreateRequest;
import com.example.enterpriselearning.web.dto.IntegrationApplicationResponse;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class IntegrationApplicationMapper {

    public IntegrationApplication toEntity(Partner partner, IntegrationApplicationCreateRequest request) {
        Instant now = Instant.now();
        return IntegrationApplication.builder()
                .partner(partner)
                .referenceNumber(request.referenceNumber())
                .contactName(request.contactName())
                .contactEmail(request.contactEmail())
                .priority(request.priority())
                .status(ApplicationStatus.SUBMITTED)
                .submittedAt(now)
                .statusUpdatedAt(now)
                .build();
    }

    public IntegrationApplicationResponse toResponse(IntegrationApplication entity) {
        return new IntegrationApplicationResponse(
                entity.getId(),
                entity.getPartner().getId(),
                entity.getReferenceNumber(),
                entity.getContactName(),
                entity.getContactEmail(),
                entity.getPriority(),
                entity.getStatus(),
                entity.getDecisionReason(),
                entity.getSubmittedAt(),
                entity.getStatusUpdatedAt()
        );
    }
}

