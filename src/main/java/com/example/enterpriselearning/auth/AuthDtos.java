package com.example.enterpriselearning.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;

public final class AuthDtos {
    private AuthDtos() { }

    public enum Role {
        ROLE_GLOBAL_ADMIN, ROLE_NEW_INTEGRATION_ADMIN, ROLE_NEW_INTEGRATION_VIEWER,
        ROLE_NEW_INTEGRATION_USER, ROLE_INVOICE_USER, ROLE_INVOICE_ADMIN,
        ROLE_INVOICE_VIEWER, ROLE_EXISTING_INT_ADMIN, ROLE_MCL_USER, ROLE_MCL_ADMIN
    }

    public record RegistrationRequestDto(@NotBlank @Size(max = 100) String username, Set<Role> roles) { }
    public record LoginRequestDto(@NotBlank @Size(max = 100) String username,
                                  @NotBlank @Size(max = 72) String password) {
        @Override public String toString() { return "LoginRequestDto[credentials redacted]"; }
    }
    public record RefreshTokenDto(@NotBlank @Size(max = 4096) String refreshToken) {
        @Override public String toString() { return "RefreshTokenDto[token redacted]"; }
    }
    public record ResetPasswordDto(@NotBlank @Size(max = 4096) String token,
                                   @NotBlank @Size(min = 12, max = 72) String newPassword) {
        @Override public String toString() { return "ResetPasswordDto[credentials redacted]"; }
    }
    public record OktaRegisterRequestDto(@NotBlank @Size(max = 16384) String token,
                                        @Size(max = 16384) String idToken) {
        @Override public String toString() { return "OktaRegisterRequestDto[tokens redacted]"; }
    }
    public record SetupTokenDto(String token) {
        @Override public String toString() { return "SetupTokenDto[token redacted]"; }
    }
    public record AuthResponseDto(String accessToken, String refreshToken, String tokenType, Long expiresIn) {
        @Override public String toString() { return "AuthResponseDto[tokens redacted]"; }
    }
    public record UserDto(Long id, String username, Set<Role> roles, boolean enabled,
                          boolean accountNonExpired, boolean credentialsNonExpired,
                          boolean accountNonLocked, boolean rolesManuallyOverridden) { }
}
