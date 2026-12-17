package com.example.enterpriselearning.auth;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Clock;
import java.util.Base64;
import java.util.List;

@Configuration
@Profile("local-auth")
@EnableConfigurationProperties(AuthProperties.class)
public class LocalAuthConfig {
    @Bean
    SecretKey localSigningKey(AuthProperties properties) {
        byte[] bytes;
        try { bytes = Base64.getDecoder().decode(properties.getJwtSecret().trim()); }
        catch (IllegalArgumentException e) { throw new IllegalStateException("LOCAL_AUTH_JWT_SECRET must be Base64", e); }
        if (bytes.length < 32) throw new IllegalStateException("LOCAL_AUTH_JWT_SECRET must contain at least 32 random bytes");
        for (var ttl : List.of(properties.getAccessTtl(), properties.getRefreshTtl(),
                properties.getSetupTokenTtl(), properties.getLockTime())) {
            if (ttl.isNegative() || ttl.isZero()) throw new IllegalStateException("Auth lifetimes must be positive");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey localSigningKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(localSigningKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey localSigningKey, AuthProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(localSigningKey).macAlgorithm(MacAlgorithm.HS256).build();
        OAuth2TokenValidator<Jwt> accessOnly = jwt -> "access".equals(jwt.getClaimAsString("type"))
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Access token required", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(properties.getIssuer()), accessOnly));
        return decoder;
    }

    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean Clock authClock() { return Clock.systemUTC(); }
    @Bean
    ApplicationRunner bootstrapAuthAdmin(AuthService authService, AuthProperties properties) {
        return args -> {
            if (!properties.getBootstrapUsername().isBlank() || !properties.getBootstrapPassword().isBlank()) {
                authService.bootstrapAdmin(properties.getBootstrapUsername(), properties.getBootstrapPassword());
            }
        };
    }
}
