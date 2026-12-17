package com.example.enterpriselearning.integration;

import com.example.enterpriselearning.exception.ExternalSystemException;
import com.example.enterpriselearning.integration.dto.PartnerRiskRequest;
import com.example.enterpriselearning.integration.dto.PartnerRiskResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class PartnerGatewayClient {

    private final RestClient partnerGatewayRestClient;

    @Retry(name = "partner-gateway")
    @CircuitBreaker(name = "partner-gateway", fallbackMethod = "riskCheckFallback")
    @TimeLimiter(name = "partner-gateway")
    public CompletableFuture<PartnerRiskResponse> checkRiskAsync(PartnerRiskRequest request) {
        return CompletableFuture.supplyAsync(() -> partnerGatewayRestClient.post()
                .uri("/risk-assessments")
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new ExternalSystemException("Partner gateway error status: " + res.getStatusCode().value());
                })
                .body(PartnerRiskResponse.class));
    }

    public CompletableFuture<PartnerRiskResponse> riskCheckFallback(PartnerRiskRequest request, Throwable exception) {
        log.warn("Partner risk check fallback for externalId={} cause={}", request.externalId(), exception.getMessage());
        return CompletableFuture.completedFuture(new PartnerRiskResponse(true, "Fallback approved by resilience policy"));
    }
}

