package com.example.enterpriselearning.auth;

import com.example.enterpriselearning.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.time.Clock;
import java.util.Base64;
import java.util.Optional;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    AuthUserRepository users;
    AuthRefreshTokenRepository refresh;
    OktaTokenVerifier okta;
    AuthProperties properties;
    AuthTokens tokens;
    AuthService service;
    BCryptPasswordEncoder passwords;
    Clock clock;
    AuthUser alice;

    @BeforeEach void setUp() {
        users = mock(AuthUserRepository.class);
        refresh = mock(AuthRefreshTokenRepository.class);
        okta = mock(OktaTokenVerifier.class);
        properties = new AuthProperties();
        properties.setJwtSecret(Base64.getEncoder().encodeToString(new byte[32]));
        clock = Clock.systemUTC();
        passwords = new BCryptPasswordEncoder(4);
        var config = new LocalAuthConfig();
        var key = config.localSigningKey(properties);
        tokens = new AuthTokens(config.jwtEncoder(key), key, properties, clock);
        service = new AuthService(users, refresh, passwords, tokens, okta, properties, clock);
        alice = new AuthUser("alice@example.com", passwords.encode("correct-password"), Set.of(AuthDtos.Role.ROLE_NEW_INTEGRATION_USER), true);
        when(users.findForUpdate("alice@example.com")).thenReturn(Optional.of(alice));
        when(users.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    @Test void registrationCreatesPendingUserWithoutAPasswordInTheRequest() {
        when(users.findByUsername("new@example.com")).thenReturn(Optional.empty());
        var result = service.register(new AuthDtos.RegistrationRequestDto(" NEW@example.com ", null));
        assertFalse(result.enabled());
        assertEquals(Set.of(AuthDtos.Role.ROLE_NEW_INTEGRATION_USER), result.roles());
        assertEquals("new@example.com", result.username());
        when(users.findByUsername("new@example.com")).thenReturn(Optional.of(alice));
        assertThrows(BusinessException.class, () -> service.register(new AuthDtos.RegistrationRequestDto("new@example.com", null)));
    }

    @Test void loginIssuesPurposeSeparatedTokensAndStoresOnlyRefreshHash() {
        var pair = service.login(new AuthDtos.LoginRequestDto("Alice@example.com", "correct-password"));
        assertEquals(900000L, pair.expiresIn());
        var config = new LocalAuthConfig();
        var decoder = config.jwtDecoder(config.localSigningKey(properties), properties);
        assertEquals("alice@example.com", decoder.decode(pair.accessToken()).getSubject());
        assertThrows(org.springframework.security.oauth2.jwt.JwtException.class, () -> decoder.decode(pair.refreshToken()));
        String temporary = tokens.issue(alice, "temporary", properties.getSetupTokenTtl());
        assertThrows(org.springframework.security.oauth2.jwt.JwtException.class, () -> decoder.decode(temporary));
        assertThrows(BusinessException.class, () -> tokens.verify(pair.accessToken(), "refresh"));
        var captor = ArgumentCaptor.forClass(AuthRefreshToken.class);
        verify(refresh).save(captor.capture());
        assertEquals(AuthService.hash(pair.refreshToken()), captor.getValue().getTokenHash());
        assertNotEquals(pair.refreshToken(), captor.getValue().getTokenHash());
    }

    @Test void wrongPasswordsLockTheAccountAndPendingUsersCannotLogin() {
        for (int i = 0; i < properties.getMaxFailedAttempts(); i++) {
            assertThrows(BusinessException.class, () -> service.login(new AuthDtos.LoginRequestDto("alice@example.com", "wrong-password")));
        }
        assertFalse(alice.isAccountNonLocked());
        assertThrows(BusinessException.class, () -> service.login(new AuthDtos.LoginRequestDto("alice@example.com", "correct-password")));
        verifyNoInteractions(refresh);
        var pending = new AuthUser("pending", passwords.encode("correct-password"), alice.getRoles(), false);
        when(users.findForUpdate("pending")).thenReturn(Optional.of(pending));
        assertThrows(BusinessException.class, () -> service.login(new AuthDtos.LoginRequestDto("pending", "correct-password")));
    }

    @Test void refreshRotatesAndRejectsReuse() {
        String token = tokens.issue(alice, "refresh", properties.getRefreshTtl());
        var stored = new AuthRefreshToken(alice, AuthService.hash(token), clock.instant().plus(properties.getRefreshTtl()));
        when(refresh.findForUpdate(AuthService.hash(token))).thenReturn(Optional.of(stored));
        var pair = service.refresh(new AuthDtos.RefreshTokenDto(token));
        verify(refresh).delete(stored);
        assertNotEquals(token, pair.refreshToken());
        when(refresh.findForUpdate(AuthService.hash(token))).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> service.refresh(new AuthDtos.RefreshTokenDto(token)));
    }

    @Test void logoutEnforcesOwnershipAndLogoutAllRevokesTheUser() {
        String token = tokens.issue(alice, "refresh", properties.getRefreshTtl());
        var error = assertThrows(BusinessException.class, () -> service.logout(new AuthDtos.RefreshTokenDto(token), "bob"));
        assertEquals(403, error.status().value());
        var stored = new AuthRefreshToken(alice, AuthService.hash(token), clock.instant().plusSeconds(60));
        when(refresh.findForUpdate(AuthService.hash(token))).thenReturn(Optional.of(stored));
        service.logout(new AuthDtos.RefreshTokenDto(token), "alice@example.com");
        verify(refresh).delete(stored);
        service.logoutFromAllDevices("ALICE@example.com");
        verify(refresh).deleteByUserUsername("alice@example.com");
    }

    @Test void oktaSynchronizesVerifiedRoles() {
        var request = new AuthDtos.OktaRegisterRequestDto("access", "id");
        when(okta.verify(request)).thenReturn(new OktaTokenVerifier.VerifiedUser("alice@example.com", Set.of(AuthDtos.Role.ROLE_INVOICE_USER)));
        assertNotNull(service.registerOktaUser(request).accessToken());
        assertEquals(Set.of(AuthDtos.Role.ROLE_INVOICE_USER), alice.getRoles());
    }

    @Test void rejectsTamperedAndExpiredTokensAndShortSigningSecrets() {
        assertThrows(BusinessException.class, () -> tokens.verify("not-a-jwt", "temporary"));
        assertThrows(BusinessException.class, () -> tokens.verify(tokens.issue(alice, "temporary", java.time.Duration.ofSeconds(-1)), "temporary"));
        properties.setJwtSecret("YWJj");
        assertThrows(IllegalStateException.class, () -> new LocalAuthConfig().localSigningKey(properties));
    }
}
