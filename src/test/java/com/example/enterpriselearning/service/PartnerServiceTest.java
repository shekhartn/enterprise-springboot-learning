package com.example.enterpriselearning.service;

import com.example.enterpriselearning.domain.Partner;
import com.example.enterpriselearning.exception.ConflictException;
import com.example.enterpriselearning.mapper.PartnerMapper;
import com.example.enterpriselearning.repository.PartnerRepository;
import com.example.enterpriselearning.testutil.TestDataFactory;
import com.example.enterpriselearning.web.dto.PartnerCreateRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PartnerServiceTest {

    @Mock
    private PartnerRepository partnerRepository;

    @Mock
    private PartnerMapper partnerMapper;

    @InjectMocks
    private PartnerService partnerService;

    private PartnerCreateRequest request;
    private Partner partner;

    @BeforeEach
    void setUp() {
        request = new PartnerCreateRequest("PARTNER-123", "Partner Name", "tech@test.com", "support@test.com", 15);
        partner = TestDataFactory.partner();
    }

    @Test
    void create_whenExternalIdExists_throwsConflict() {
        when(partnerRepository.existsByExternalId("PARTNER-123")).thenReturn(true);

        assertThatThrownBy(() -> partnerService.create(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void create_whenValid_savesPartner() {
        when(partnerRepository.existsByExternalId("PARTNER-123")).thenReturn(false);
        when(partnerMapper.toEntity(request)).thenReturn(partner);
        when(partnerRepository.save(any(Partner.class))).thenReturn(partner);
        when(partnerMapper.toResponse(partner)).thenCallRealMethod();

        var response = partnerService.create(request);

        assertThat(response.externalId()).isEqualTo("PARTNER-100");
    }
}

