package com.example.enterpriselearning.web.dto;

import com.example.enterpriselearning.validation.ValidDecisionReason;
import com.example.enterpriselearning.validation.ValidationGroups;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@ValidDecisionReason(groups = ValidationGroups.OnDecision.class)
public record ApplicationDecisionRequest(
        @NotNull(groups = ValidationGroups.OnDecision.class) Decision decision,
        @Size(max = 500, groups = ValidationGroups.OnDecision.class) String reason
) {
    public enum Decision {
        APPROVE,
        REJECT
    }
}

