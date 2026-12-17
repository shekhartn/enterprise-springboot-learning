package com.example.enterpriselearning.auth;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "auth_users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 100)
    private String username;
    @Column(nullable = false, length = 100)
    private String passwordHash;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "auth_user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role", nullable = false, length = 40)
    @Enumerated(EnumType.STRING)
    private Set<AuthDtos.Role> roles = new HashSet<>();
    @Column(nullable = false)
    private boolean enabled;
    @Column(nullable = false)
    private boolean accountNonExpired = true;
    @Column(nullable = false)
    private boolean credentialsNonExpired = true;
    @Column(nullable = false)
    private boolean accountNonLocked = true;
    @Column(nullable = false)
    private boolean rolesManuallyOverridden;
    @Column(nullable = false)
    private int failedAttempts;
    private Instant lockUntil;
    @Column(length = 64)
    private String passwordResetJti;
    private Instant passwordResetExpiration;

    public AuthUser(String username, String passwordHash, Set<AuthDtos.Role> roles, boolean enabled) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.roles = new HashSet<>(roles);
        this.enabled = enabled;
    }

    public void issueReset(String jti, Instant expiry) {
        passwordResetJti = jti;
        passwordResetExpiration = expiry;
    }

    public void resetPassword(String passwordHash) {
        this.passwordHash = passwordHash;
        enabled = true;
        passwordResetJti = null;
        passwordResetExpiration = null;
        loginSucceeded();
    }

    public void loginFailed(int maxAttempts, Instant until) {
        failedAttempts++;
        if (failedAttempts >= maxAttempts) {
            accountNonLocked = false;
            lockUntil = until;
        }
    }

    public void loginSucceeded() {
        failedAttempts = 0;
        accountNonLocked = true;
        lockUntil = null;
    }

    public void syncRoles(Set<AuthDtos.Role> roles) {
        if (!rolesManuallyOverridden) this.roles = new HashSet<>(roles);
    }

    public AuthDtos.UserDto toDto() {
        return new AuthDtos.UserDto(id, username, Set.copyOf(roles), enabled, accountNonExpired,
                credentialsNonExpired, accountNonLocked, rolesManuallyOverridden);
    }
}
