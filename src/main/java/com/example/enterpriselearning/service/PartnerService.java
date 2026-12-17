package com.example.enterpriselearning.service;

import com.example.enterpriselearning.exception.ConflictException;
import com.example.enterpriselearning.exception.NotFoundException;
import com.example.enterpriselearning.mapper.PartnerMapper;
import com.example.enterpriselearning.repository.PartnerRepository;
import com.example.enterpriselearning.web.dto.PartnerCreateRequest;
import com.example.enterpriselearning.web.dto.PartnerResponse;
import com.example.enterpriselearning.web.dto.PartnerUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PartnerService {

    private final PartnerRepository partnerRepository;
    private final PartnerMapper partnerMapper;

    @Transactional
    public PartnerResponse create(PartnerCreateRequest request) {
        if (partnerRepository.existsByExternalId(request.externalId())) {
            throw new ConflictException("Partner external id already exists: " + request.externalId());
        }
        return partnerMapper.toResponse(partnerRepository.save(partnerMapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public PartnerResponse getById(Long id) {
        return partnerRepository.findById(id)
                .map(partnerMapper::toResponse)
                .orElseThrow(() -> new NotFoundException("Partner not found: " + id));
    }

    @Transactional(readOnly = true)
    public Page<PartnerResponse> getAll(Pageable pageable) {
        return partnerRepository.findAll(pageable).map(partnerMapper::toResponse);
    }

    @Transactional
    public PartnerResponse update(Long id, PartnerUpdateRequest request) {
        return partnerRepository.findById(id)
                .map(partner -> {
                    partnerMapper.updateEntity(partner, request);
                    return partnerMapper.toResponse(partnerRepository.save(partner));
                })
                .orElseThrow(() -> new NotFoundException("Partner not found: " + id));
    }
}

