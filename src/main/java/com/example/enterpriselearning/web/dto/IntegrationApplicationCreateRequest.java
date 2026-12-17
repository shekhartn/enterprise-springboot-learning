package com.example.enterpriselearning.web.dto;

import com.example.enterpriselearning.validation.ValidationGroups;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IntegrationApplicationCreateRequest(
        @NotBlank(groups = ValidationGroups.OnCreate.class) @Size(max = 40) String referenceNumber,
        @NotBlank(groups = ValidationGroups.OnCreate.class) @Size(max = 120) String contactName,
        @Email(groups = ValidationGroups.OnCreate.class) @NotBlank(groups = ValidationGroups.OnCreate.class) String contactEmail,
        @Min(value = 1, groups = ValidationGroups.OnCreate.class) @Max(value = 5, groups = ValidationGroups.OnCreate.class) Integer priority
) {
}

