package com.example.enterpriselearning.web.dto;

import com.example.enterpriselearning.validation.PartnerExternalId;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PartnerCreateRequest(
        @PartnerExternalId String externalId,
        @NotBlank @Size(max = 150) String name,
        @Email @NotBlank @Size(max = 200) String technicalEmail,
        @Email @NotBlank @Size(max = 200) String supportEmail,
        @Min(1) @Max(1000) Integer maxConnections
) {
}

