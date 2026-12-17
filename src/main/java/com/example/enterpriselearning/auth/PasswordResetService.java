package com.example.enterpriselearning.auth;

import com.example.enterpriselearning.exception.BusinessException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;
import java.time.Clock;

@Service
@Profile("local-auth")
public class PasswordResetService {
    private final AuthUserRepository users;
    private final AuthRefreshTokenRepository refreshTokens;
    private final AuthTokens tokens;
    private final PasswordEncoder passwords;
    private final JavaMailSender mail;
    private final AuthProperties properties;
    private final Clock clock;

    public PasswordResetService(AuthUserRepository users, AuthRefreshTokenRepository refreshTokens,
                                AuthTokens tokens, PasswordEncoder passwords, JavaMailSender mail,
                                AuthProperties properties, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.tokens = tokens;
        this.passwords = passwords;
        this.mail = mail;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public String getPasswordSetupToken(String username) {
        AuthUser user = findUser(username);
        if (user.isEnabled()) throw new BusinessException(HttpStatus.CONFLICT, "ALREADY_SETUP", "User is already setup");
        return issue(user);
    }

    @Transactional
    public void sendPasswordResetToken(String username) {
        AuthUser user = findUser(username);
        String token = issue(user);
        String link = UriComponentsBuilder.fromUriString(properties.getResetPageUrl())
                .queryParam("token", token).build().encode().toUriString();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.getMailFrom());
        message.setTo(user.getUsername());
        message.setSubject("Reset your password");
        message.setText("Use this single-use link to set your password: " + link
                + "\nIt expires in " + properties.getSetupTokenTtl().toMinutes() + " minutes.");
        try { mail.send(message); }
        catch (MailException e) {
            // Do not log the SMTP exception: it may contain the reset link or recipient.
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "RESET_DELIVERY_FAILED", "Could not send reset link");
        }
    }

    private String issue(AuthUser user) {
        String token = tokens.issue(user, "temporary", properties.getSetupTokenTtl());
        var jwt = tokens.verify(token, "temporary");
        user.issueReset(jwt.getId(), jwt.getExpiresAt());
        return token;
    }

    @Transactional
    public void validateResetToken(String token) { validate(token); }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        AuthService.validatePassword(newPassword);
        AuthUser user = validate(token);
        user.resetPassword(passwords.encode(newPassword));
        refreshTokens.deleteByUserUsername(user.getUsername());
    }

    private AuthUser validate(String token) {
        var jwt = tokens.verify(token, "temporary");
        AuthUser user = users.findForUpdate(jwt.getSubject()).orElseThrow(PasswordResetService::invalidToken);
        if (!jwt.getId().equals(user.getPasswordResetJti()) || user.getPasswordResetExpiration() == null
                || !user.getPasswordResetExpiration().isAfter(clock.instant())) throw invalidToken();
        return user;
    }

    private AuthUser findUser(String username) {
        return users.findForUpdate(AuthService.normalize(username)).orElseThrow(() ->
                new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
    }

    private static BusinessException invalidToken() {
        return new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_RESET_TOKEN", "Invalid or used token");
    }
}
