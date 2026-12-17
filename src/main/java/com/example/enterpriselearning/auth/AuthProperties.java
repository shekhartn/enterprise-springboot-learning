package com.example.enterpriselearning.auth;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Getter
@Setter
@Validated
@ConfigurationProperties("local-auth")
public class AuthProperties {
    private String jwtSecret = "EZ3IcYC0u/YNvUSumhNZGq8i0RSzzwOy3sVwAp8C4CM=";
    private String issuer = "https://enterprise-learning.local";
    @NotNull private Duration accessTtl = Duration.ofMinutes(15);
    @NotNull private Duration refreshTtl = Duration.ofDays(7);
    @NotNull private Duration setupTokenTtl = Duration.ofMinutes(30);
    @NotNull private Duration lockTime = Duration.ofMinutes(15);
    @Min(1) private int maxFailedAttempts = 5;
    private String bootstrapUsername = "shekhart";
    private String bootstrapPassword = "Karthik@123";
    private String resetPageUrl = "http://localhost:3000/set-password";
    private String mailFrom = "no-reply@example.local";
    private String oktaIssuer = "";
    private String oktaAudience = "";
    private String oktaClientId = "";
    private Map<String, Set<AuthDtos.Role>> oktaGroupRoles = new HashMap<>();
}
