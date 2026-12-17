package com.example.enterpriselearning.auth;

import com.example.enterpriselearning.exception.BusinessException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

@Component
@Profile("local-auth")
public class OktaTokenVerifier {
    private final AuthProperties properties;
    private JwtDecoder accessDecoder;
    private JwtDecoder idDecoder;

    public OktaTokenVerifier(AuthProperties properties) { this.properties = properties; }

    synchronized void initialize() {
        if (accessDecoder != null) return;
        if (properties.getOktaIssuer().isBlank() || properties.getOktaAudience().isBlank()
                || properties.getOktaClientId().isBlank()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "OKTA_NOT_CONFIGURED", "Configure Okta issuer, audience and client ID");
        }
        JwtDecoder access = decoder(properties.getOktaAudience());
        JwtDecoder id = decoder(properties.getOktaClientId());
        accessDecoder = access;
        idDecoder = id;
    }

    private JwtDecoder decoder(String audience) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withIssuerLocation(properties.getOktaIssuer()).build();
        configureValidators(decoder, properties.getOktaIssuer(), audience);
        return decoder;
    }

    static void configureValidators(NimbusJwtDecoder decoder, String issuer, String audience) {
        OAuth2TokenValidator<Jwt> audienceValidator = jwt -> jwt.getAudience() != null && jwt.getAudience().contains(audience)
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid audience", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer), audienceValidator));
    }

    public VerifiedUser verify(AuthDtos.OktaRegisterRequestDto request) {
        initialize();
        try {
            Jwt access = accessDecoder.decode(request.token());
            if (request.idToken() == null || request.idToken().isBlank()) throw new IllegalArgumentException();
            Jwt id = idDecoder.decode(request.idToken());
            if (access.getExpiresAt() == null || id.getExpiresAt() == null || access.getSubject() == null
                    || access.getSubject().isBlank() || !access.getSubject().equals(id.getSubject())) {
                throw new IllegalArgumentException();
            }
            Object groupsClaim = id.getClaims().get("groups");
            if (!(groupsClaim instanceof Collection<?> groups) || groups.stream().anyMatch(g -> !(g instanceof String))) {
                throw new IllegalArgumentException();
            }
            Set<AuthDtos.Role> roles = new HashSet<>();
            properties.getOktaGroupRoles().forEach((group, mappedRoles) -> {
                if (groups.contains(group)) roles.addAll(mappedRoles);
            });
            if (roles.isEmpty()) throw new BusinessException(HttpStatus.FORBIDDEN, "UNAUTHORIZED_OKTA_GROUP", "No authorized IdP group");
            return new VerifiedUser(AuthService.normalize(access.getSubject()), Set.copyOf(roles));
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_OKTA_TOKEN", "Invalid IdP token or groups");
        }
    }

    public record VerifiedUser(String username, Set<AuthDtos.Role> roles) { }
}

