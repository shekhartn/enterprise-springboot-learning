package com.example.enterpriselearning.web;

import com.example.enterpriselearning.service.IntegrationApplicationService;
import com.example.enterpriselearning.validation.ValidationGroups;
import com.example.enterpriselearning.web.dto.ApplicationDecisionRequest;
import com.example.enterpriselearning.web.dto.IntegrationApplicationCreateRequest;
import com.example.enterpriselearning.web.dto.IntegrationApplicationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Validated
@Tag(name = "Integration applications", description = "Submit, review, and retrieve applications")
@SecurityRequirement(name = "bearerAuth")
public class IntegrationApplicationController {

    private final IntegrationApplicationService applicationService;

    @Operation(summary = "Submit an integration application", description = "Requires an authenticated user.")
    @ApiResponse(responseCode = "200", description = "Application submitted")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Partner not found")
    @ApiResponse(responseCode = "409", description = "Duplicate reference or risk validation failed")
    @PostMapping("/partners/{partnerId}/applications")
    public IntegrationApplicationResponse submit(
            @PathVariable Long partnerId,
            @Validated(ValidationGroups.OnCreate.class) @RequestBody IntegrationApplicationCreateRequest request
    ) {
        return applicationService.submit(partnerId, request);
    }

    @Operation(summary = "Approve or reject an application", description = "Requires an authenticated user.")
    @ApiResponse(responseCode = "200", description = "Decision recorded")
    @ApiResponse(responseCode = "400", description = "Invalid decision")
    @ApiResponse(responseCode = "404", description = "Application not found")
    @ApiResponse(responseCode = "409", description = "Application cannot be decided in its current state")
    @PatchMapping("/applications/{applicationId}/decision")
    public IntegrationApplicationResponse decide(
            @PathVariable Long applicationId,
            @Validated(ValidationGroups.OnDecision.class) @RequestBody ApplicationDecisionRequest request
    ) {
        return applicationService.decide(applicationId, request);
    }

    @Operation(summary = "Get an application", description = "Requires an authenticated user.")
    @ApiResponse(responseCode = "200", description = "Application found")
    @ApiResponse(responseCode = "404", description = "Application not found")
    @GetMapping("/applications/{applicationId}")
    public IntegrationApplicationResponse getById(@PathVariable Long applicationId) {
        return applicationService.getById(applicationId);
    }

    @Operation(summary = "List a partner's applications", description = "Requires USER, REVIEWER, or ADMIN role. Supports pagination and sorting.")
    @ApiResponse(responseCode = "200", description = "Application page returned")
    @GetMapping("/partners/{partnerId}/applications")
    public Page<IntegrationApplicationResponse> listByPartner(@PathVariable Long partnerId, Pageable pageable) {
        return applicationService.listByPartner(partnerId, pageable);
    }
}
