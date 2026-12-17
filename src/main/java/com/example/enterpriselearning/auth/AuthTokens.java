package com.example.enterpriselearning.auth;

import com.example.enterpriselearning.exception.BusinessException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

@Component
@Profile("local-auth")
public class AuthTokens {
    private final JwtEncoder encoder;
    private final NimbusJwtDecoder decoder;
    private final AuthProperties properties;
    private final Clock clock;

    public AuthTokens(JwtEncoder encoder, SecretKey localSigningKey, AuthProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
        decoder = NimbusJwtDecoder.withSecretKey(localSigningKey).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.getIssuer()));
    }

    public String issue(AuthUser user, String type, Duration ttl) {
        var now = clock.instant();
        var claims = JwtClaimsSet.builder().issuer(properties.getIssuer()).subject(user.getUsername())
                .issuedAt(now).expiresAt(now.plus(ttl)).id(UUID.randomUUID().toString())
                .claim("type", type);
        if ("access".equals(type)) claims.claim("roles", user.getRoles().stream().map(Enum::name).sorted().toList());
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims.build())).getTokenValue();
    }

    public Jwt verify(String token, String type) {
        try {
            Jwt jwt = decoder.decode(token);
            if (!type.equals(jwt.getClaimAsString("type")) || jwt.getSubject() == null || jwt.getSubject().isBlank()
                    || jwt.getId() == null || jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(clock.instant())) {
                throw new IllegalArgumentException("Invalid token claims");
            }
            return jwt;
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_TOKEN", "Invalid or expired token");
        }
    }
}

