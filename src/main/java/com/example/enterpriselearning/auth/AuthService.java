package com.example.enterpriselearning.auth;

import com.example.enterpriselearning.exception.BusinessException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
@Profile("local-auth")
public class AuthService {
    private final AuthUserRepository users;
    private final AuthRefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwords;
    private final AuthTokens tokens;
    private final OktaTokenVerifier okta;
    private final AuthProperties properties;
    private final Clock clock;
    private final String dummyPassword;

    public AuthService(AuthUserRepository users, AuthRefreshTokenRepository refreshTokens,
                       PasswordEncoder passwords, AuthTokens tokens, OktaTokenVerifier okta,
                       AuthProperties properties, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwords = passwords;
        this.tokens = tokens;
        this.okta = okta;
        this.properties = properties;
        this.clock = clock;
        dummyPassword = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public void bootstrapAdmin(String username, String password) {
        String normalized = normalize(username);
        validatePassword(password);
        if (users.count() == 0) users.save(new AuthUser(normalized, passwords.encode(password),
                Set.of(AuthDtos.Role.ROLE_GLOBAL_ADMIN), true));
    }

    @Transactional
    public AuthDtos.UserDto register(AuthDtos.RegistrationRequestDto request) {
        String username = normalize(request.username());
        if (users.findByUsername(username).isPresent()) {
            throw new BusinessException(HttpStatus.CONFLICT, "USERNAME_EXISTS", "Username is already taken");
        }
        Set<AuthDtos.Role> roles = request.roles() == null || request.roles().isEmpty()
                ? Set.of(AuthDtos.Role.ROLE_NEW_INTEGRATION_USER) : request.roles();
        if (roles.stream().anyMatch(java.util.Objects::isNull)) throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_ROLE", "Roles cannot contain null");
        return users.save(new AuthUser(username, passwords.encode(UUID.randomUUID().toString()), roles, false)).toDto();
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public AuthDtos.AuthResponseDto login(AuthDtos.LoginRequestDto request) {
        AuthUser user = users.findForUpdate(normalize(request.username())).orElse(null);
        boolean matches = request.password().getBytes(StandardCharsets.UTF_8).length <= 72
                && passwords.matches(request.password(), user == null ? dummyPassword : user.getPasswordHash());
        if (user == null) throw invalidCredentials();
        if (!user.isAccountNonLocked() && user.getLockUntil() != null && !user.getLockUntil().isAfter(clock.instant())) {
            user.loginSucceeded();
        }
        validateAccount(user);
        if (!matches) {
            user.loginFailed(properties.getMaxFailedAttempts(), clock.instant().plus(properties.getLockTime()));
            throw invalidCredentials();
        }
        user.loginSucceeded();
        return issuePair(user);
    }

    @Transactional
    public AuthDtos.AuthResponseDto refresh(AuthDtos.RefreshTokenDto request) {
        var jwt = tokens.verify(request.refreshToken(), "refresh");
        AuthUser user = findUser(jwt.getSubject());
        AuthRefreshToken stored = refreshTokens.findForUpdate(hash(request.refreshToken())).orElseThrow(AuthService::invalidCredentials);
        if (!stored.getExpiresAt().isAfter(clock.instant()) || !stored.getUser().getUsername().equals(user.getUsername())) {
            throw invalidCredentials();
        }
        validateAccount(user);
        refreshTokens.delete(stored);
        return issuePair(user);
    }

    @Transactional
    public void logout(AuthDtos.RefreshTokenDto request, String principal) {
        var jwt = tokens.verify(request.refreshToken(), "refresh");
        if (!normalize(principal).equals(jwt.getSubject())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "TOKEN_NOT_OWNED", "Refresh token belongs to another user");
        }
        findUser(jwt.getSubject());
        refreshTokens.findForUpdate(hash(request.refreshToken())).ifPresent(stored -> {
            if (!stored.getUser().getUsername().equals(normalize(principal))) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "TOKEN_NOT_OWNED", "Refresh token belongs to another user");
            }
            refreshTokens.delete(stored);
        });
    }

    @Transactional
    public void logoutFromAllDevices(String username) {
        AuthUser user = findUser(normalize(username));
        refreshTokens.deleteByUserUsername(user.getUsername());
    }

    @Transactional
    public AuthDtos.AuthResponseDto registerOktaUser(AuthDtos.OktaRegisterRequestDto request) {
        var verified = okta.verify(request);
        AuthUser user = users.findForUpdate(verified.username()).orElse(null);
        if (user == null) {
            user = users.save(new AuthUser(verified.username(), passwords.encode(UUID.randomUUID().toString()), verified.roles(), true));
        } else {
            validateAccount(user);
            user.syncRoles(verified.roles());
        }
        return issuePair(user);
    }

    private AuthDtos.AuthResponseDto issuePair(AuthUser user) {
        String access = tokens.issue(user, "access", properties.getAccessTtl());
        String refresh = tokens.issue(user, "refresh", properties.getRefreshTtl());
        refreshTokens.save(new AuthRefreshToken(user, hash(refresh), clock.instant().plus(properties.getRefreshTtl())));
        // Match the reference AuthResponseDto: expiration is expressed in milliseconds.
        return new AuthDtos.AuthResponseDto(access, refresh, "Bearer", properties.getAccessTtl().toMillis());
    }

    private AuthUser findUser(String username) {
        return users.findForUpdate(username).orElseThrow(() ->
                new BusinessException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found"));
    }

    private void validateAccount(AuthUser user) {
        if (!user.isEnabled() || !user.isAccountNonExpired() || !user.isCredentialsNonExpired()) throw invalidCredentials();
        if (!user.isAccountNonLocked()) throw new BusinessException(HttpStatus.UNAUTHORIZED, "ACCOUNT_LOCKED", "Account is locked");
    }

    static String normalize(String username) {
        if (username == null || username.isBlank() || username.trim().length() > 100) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_USERNAME", "Username must contain 1 to 100 characters");
        }
        return username.trim().toLowerCase(Locale.ROOT);
    }

    static void validatePassword(String password) {
        if (password == null || password.isBlank() || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PASSWORD", "Password must be at least 12 characters and at most 72 UTF-8 bytes");
        }
    }

    static String hash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    private static BusinessException invalidCredentials() {
        return new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid credentials or refresh token");
    }
}

