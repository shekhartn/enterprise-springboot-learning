package com.example.enterpriselearning.service;

import com.example.enterpriselearning.config.FeatureFlagsProperties;
import com.example.enterpriselearning.domain.ApplicationStatus;
import com.example.enterpriselearning.domain.IntegrationApplication;
import com.example.enterpriselearning.domain.Partner;
import com.example.enterpriselearning.event.ApplicationStatusChangedEvent;
import com.example.enterpriselearning.exception.ConflictException;
import com.example.enterpriselearning.exception.FeatureDisabledException;
import com.example.enterpriselearning.exception.NotFoundException;
import com.example.enterpriselearning.integration.PartnerGatewayClient;
import com.example.enterpriselearning.integration.dto.PartnerRiskRequest;
import com.example.enterpriselearning.integration.dto.PartnerRiskResponse;
import com.example.enterpriselearning.mapper.IntegrationApplicationMapper;
import com.example.enterpriselearning.repository.IntegrationApplicationRepository;
import com.example.enterpriselearning.repository.PartnerRepository;
import com.example.enterpriselearning.web.dto.ApplicationDecisionRequest;
import com.example.enterpriselearning.web.dto.IntegrationApplicationCreateRequest;
import com.example.enterpriselearning.web.dto.IntegrationApplicationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class IntegrationApplicationService {

    private final PartnerRepository partnerRepository;
    private final IntegrationApplicationRepository applicationRepository;
    private final IntegrationApplicationMapper mapper;
    private final FeatureFlagsProperties featureFlags;
    private final PartnerGatewayClient partnerGatewayClient;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public IntegrationApplicationResponse submit(Long partnerId, IntegrationApplicationCreateRequest request) {
        if (!featureFlags.applicationSubmissionEnabled()) {
            throw new FeatureDisabledException("Application submission is disabled");
        }

        Partner partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new NotFoundException("Partner not found: " + partnerId));

        if (applicationRepository.existsByReferenceNumber(request.referenceNumber())) {
            throw new ConflictException("Application reference already exists: " + request.referenceNumber());
        }

        IntegrationApplication application = mapper.toEntity(partner, request);

        if (featureFlags.partnerExternalSyncEnabled()) {
            PartnerRiskResponse riskResponse = partnerGatewayClient.checkRiskAsync(new PartnerRiskRequest(
                    partner.getExternalId(),
                    request.referenceNumber(),
                    request.priority()
            )).join();
            if (!riskResponse.approved()) {
                throw new ConflictException("Partner risk validation failed: " + riskResponse.reason());
            }
        }

        return mapper.toResponse(applicationRepository.save(application));
    }

    @Transactional
    public IntegrationApplicationResponse decide(Long applicationId, ApplicationDecisionRequest request) {
        IntegrationApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Integration application not found: " + applicationId));

        if (application.getStatus() != ApplicationStatus.SUBMITTED && application.getStatus() != ApplicationStatus.UNDER_REVIEW) {
            throw new ConflictException("Only submitted/review applications can be decided");
        }

        ApplicationStatus newStatus = request.decision() == ApplicationDecisionRequest.Decision.APPROVE
                ? ApplicationStatus.APPROVED
                : ApplicationStatus.REJECTED;

        application.setStatus(newStatus);
        application.setDecisionReason(request.reason());
        application.setStatusUpdatedAt(Instant.now());
        IntegrationApplication saved = applicationRepository.save(application);

        eventPublisher.publishEvent(new ApplicationStatusChangedEvent(
                saved.getId(),
                saved.getReferenceNumber(),
                saved.getContactEmail(),
                saved.getStatus(),
                saved.getDecisionReason()
        ));

        return mapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public IntegrationApplicationResponse getById(Long id) {
        return applicationRepository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> new NotFoundException("Integration application not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<IntegrationApplicationResponse> listByPartner(Long partnerId, Pageable pageable) {
        return applicationRepository.findByPartnerId(partnerId, pageable).map(mapper::toResponse);
    }
}

