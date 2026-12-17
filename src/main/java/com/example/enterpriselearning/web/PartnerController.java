package com.example.enterpriselearning.web;

import com.example.enterpriselearning.service.PartnerService;
import com.example.enterpriselearning.web.dto.PartnerCreateRequest;
import com.example.enterpriselearning.web.dto.PartnerResponse;
import com.example.enterpriselearning.web.dto.PartnerUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/partners")
@RequiredArgsConstructor
@Tag(name = "Partners", description = "Register and manage integration partners")
@SecurityRequirement(name = "bearerAuth")
public class PartnerController {

    private final PartnerService partnerService;

    @Operation(summary = "Register a partner", description = "Requires the ADMIN role.")
    @ApiResponse(responseCode = "201", description = "Partner registered")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "409", description = "Partner already exists")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public PartnerResponse create(@Valid @RequestBody PartnerCreateRequest request) {
        return partnerService.create(request);
    }

    @Operation(summary = "Get a partner", description = "Requires USER, REVIEWER, or ADMIN role.")
    @ApiResponse(responseCode = "200", description = "Partner found")
    @ApiResponse(responseCode = "404", description = "Partner not found")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER', 'REVIEWER', 'ADMIN')")
    public PartnerResponse getById(@PathVariable Long id) {
        return partnerService.getById(id);
    }

    @Operation(summary = "List partners", description = "Requires USER, REVIEWER, or ADMIN role. Supports pagination and sorting.")
    @ApiResponse(responseCode = "200", description = "Partner page returned")
    @GetMapping
    @PreAuthorize("hasAnyRole('USER', 'REVIEWER', 'ADMIN')")
    public Page<PartnerResponse> getAll(Pageable pageable) {
        return partnerService.getAll(pageable);
    }

    @Operation(summary = "Update a partner", description = "Requires the ADMIN role.")
    @ApiResponse(responseCode = "200", description = "Partner updated")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "Partner not found")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public PartnerResponse update(@PathVariable Long id, @Valid @RequestBody PartnerUpdateRequest request) {
        return partnerService.update(id, request);
    }
}

