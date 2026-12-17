package com.example.enterpriselearning.mapper;

import com.example.enterpriselearning.domain.Partner;
import com.example.enterpriselearning.web.dto.PartnerCreateRequest;
import com.example.enterpriselearning.web.dto.PartnerResponse;
import com.example.enterpriselearning.web.dto.PartnerUpdateRequest;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class PartnerMapper {

    public Partner toEntity(PartnerCreateRequest request) {
        Instant now = Instant.now();
        return Partner.builder()
                .externalId(request.externalId())
                .name(request.name())
                .technicalEmail(request.technicalEmail())
                .supportEmail(request.supportEmail())
                .maxConnections(request.maxConnections())
                .active(true)
                .createdAt(now)
                .updatedAt(now)
                .build();
    }

    public void updateEntity(Partner partner, PartnerUpdateRequest request) {
        partner.setName(request.name());
        partner.setTechnicalEmail(request.technicalEmail());
        partner.setSupportEmail(request.supportEmail());
        partner.setMaxConnections(request.maxConnections());
        partner.setActive(request.active());
        partner.setUpdatedAt(Instant.now());
    }

    public PartnerResponse toResponse(Partner partner) {
        return new PartnerResponse(
                partner.getId(),
                partner.getExternalId(),
                partner.getName(),
                partner.getTechnicalEmail(),
                partner.getSupportEmail(),
                partner.getMaxConnections(),
                partner.isActive(),
                partner.getCreatedAt(),
                partner.getUpdatedAt()
        );
    }
}

