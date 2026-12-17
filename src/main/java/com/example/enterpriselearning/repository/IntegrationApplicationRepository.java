package com.example.enterpriselearning.repository;

import com.example.enterpriselearning.domain.ApplicationStatus;
import com.example.enterpriselearning.domain.IntegrationApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IntegrationApplicationRepository extends JpaRepository<IntegrationApplication, Long> {

    Page<IntegrationApplication> findByPartnerId(Long partnerId, Pageable pageable);

    Page<IntegrationApplication> findByStatus(ApplicationStatus status, Pageable pageable);

    boolean existsByReferenceNumber(String referenceNumber);
}

