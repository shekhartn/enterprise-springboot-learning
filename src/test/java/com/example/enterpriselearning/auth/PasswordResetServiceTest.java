package com.example.enterpriselearning.auth;

import com.example.enterpriselearning.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.time.Clock;
import java.util.Base64;
import java.util.Optional;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PasswordResetServiceTest {
    AuthUserRepository users;
    AuthRefreshTokenRepository refresh;
    JavaMailSender mail;
    PasswordResetService service;
    AuthTokens tokens;
    AuthProperties properties;
    BCryptPasswordEncoder passwords;
    AuthUser user;

    @BeforeEach void setUp() {
        users = mock(AuthUserRepository.class);
        refresh = mock(AuthRefreshTokenRepository.class);
        mail = mock(JavaMailSender.class);
        properties = new AuthProperties();
        properties.setJwtSecret(Base64.getEncoder().encodeToString(new byte[32]));
        passwords = new BCryptPasswordEncoder(4);
        var config = new LocalAuthConfig();
        var key = config.localSigningKey(properties);
        tokens = new AuthTokens(config.jwtEncoder(key), key, properties, Clock.systemUTC());
        service = new PasswordResetService(users, refresh, tokens, passwords, mail, properties, Clock.systemUTC());
        user = new AuthUser("alice@example.com", passwords.encode("old-password"), Set.of(AuthDtos.Role.ROLE_NEW_INTEGRATION_USER), false);
        when(users.findForUpdate("alice@example.com")).thenReturn(Optional.of(user));
    }

    @Test void setupValidationIsNonConsumingAndResetActivatesAndConsumes() {
        String token = service.getPasswordSetupToken("Alice@example.com");
        service.validateResetToken(token);
        service.validateResetToken(token);
        service.resetPassword(token, "new-strong-password");
        assertTrue(user.isEnabled());
        assertTrue(passwords.matches("new-strong-password", user.getPasswordHash()));
        assertNull(user.getPasswordResetJti());
        assertNull(user.getPasswordResetExpiration());
        verify(refresh).deleteByUserUsername("alice@example.com");
        assertThrows(BusinessException.class, () -> service.resetPassword(token, "another-password"));
    }

    @Test void reissuingInvalidatesEarlierSetupToken() {
        String first = service.getPasswordSetupToken("alice@example.com");
        String second = service.getPasswordSetupToken("alice@example.com");
        assertThrows(BusinessException.class, () -> service.validateResetToken(first));
        assertDoesNotThrow(() -> service.validateResetToken(second));
    }

    @Test void activeAccountCanRecoverThroughMailedTokenButCannotGetSetupToken() {
        user.resetPassword(passwords.encode("old-password"));
        assertThrows(BusinessException.class, () -> service.getPasswordSetupToken("alice@example.com"));
        service.sendPasswordResetToken("alice@example.com");
        var captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(captor.capture());
        var message = captor.getValue();
        assertArrayEquals(new String[]{"alice@example.com"}, message.getTo());
        var matcher = java.util.regex.Pattern.compile("token=([^\\s]+)").matcher(message.getText());
        assertTrue(matcher.find());
        String token = matcher.group(1);
        service.validateResetToken(token);
        service.resetPassword(token, "recovered-password");
        assertTrue(passwords.matches("recovered-password", user.getPasswordHash()));
    }

    @Test void rejectsWrongPurposeExpiredStateAndUnknownUsers() {
        String token = service.getPasswordSetupToken("alice@example.com");
        user.issueReset(user.getPasswordResetJti(), java.time.Instant.now().minusSeconds(1));
        assertThrows(BusinessException.class, () -> service.validateResetToken(token));
        String access = tokens.issue(user, "access", properties.getAccessTtl());
        assertThrows(BusinessException.class, () -> service.validateResetToken(access));
        when(users.findForUpdate("unknown")).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> service.sendPasswordResetToken("unknown"));
    }

    @Test void deliveryFailureDoesNotReportSuccessOrExposeCredentials() {
        doThrow(new MailSendException("sensitive SMTP failure")).when(mail).send(any(SimpleMailMessage.class));
        var error = assertThrows(BusinessException.class, () -> service.sendPasswordResetToken("alice@example.com"));
        assertEquals(503, error.status().value());
        assertEquals("Could not send reset link", error.getMessage());
    }
}
