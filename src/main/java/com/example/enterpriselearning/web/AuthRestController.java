package com.example.enterpriselearning.web;

import com.example.enterpriselearning.auth.AuthDtos.*;
import com.example.enterpriselearning.auth.AuthService;
import com.example.enterpriselearning.auth.PasswordResetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("local-auth")
@RequestMapping({"/api/opchub/auth", "/api/v1/auth"})
@Tag(name = "Authorization Controller", description = "Manage authentication, setup, password recovery and Okta synchronization")
public class AuthRestController {
    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    public AuthRestController(AuthService authService, PasswordResetService passwordResetService) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/register")
    @PreAuthorize("hasRole('GLOBAL_ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Register a pending user", description = "Requires GLOBAL_ADMIN. No password is supplied; use setup-token and reset-password next.")
    public ResponseEntity<UserDto> register(@Valid @RequestBody RegistrationRequestDto request) {
        return ok(authService.register(request));
    }

    @PostMapping("/login")
    @Operation(summary = "Log in with username and password")
    public ResponseEntity<AuthResponseDto> login(@Valid @RequestBody LoginRequestDto request) {
        return ok(authService.login(request));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate a refresh token and issue new tokens")
    public ResponseEntity<AuthResponseDto> refreshToken(@Valid @RequestBody RefreshTokenDto request) {
        return ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Log out the refresh token owned by the authenticated user")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenDto request, Authentication authentication) {
        authService.logout(request, authentication.getName());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).build();
    }

    @PostMapping("/logout-all")
    @PreAuthorize("hasRole('GLOBAL_ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Log a user out from all devices", description = "Requires GLOBAL_ADMIN; username is a query or form parameter.")
    public ResponseEntity<Void> logoutFromAllDevices(@RequestParam @NotBlank @Size(max = 100) String username) {
        authService.logoutFromAllDevices(username);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).build();
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Send a single-use password recovery link by email")
    public ResponseEntity<String> forgotPassword(@RequestParam @NotBlank @Size(max = 100) String username) {
        passwordResetService.sendPasswordResetToken(username);
        return ok("Reset link sent");
    }

    @GetMapping("/get-setup-token")
    @PreAuthorize("hasRole('GLOBAL_ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get a pending user's setup token", description = "Requires GLOBAL_ADMIN for safe credential delivery. Reissuing invalidates earlier tokens.")
    public ResponseEntity<SetupTokenDto> getSetupToken(@RequestParam @NotBlank @Size(max = 100) String username) {
        return ok(new SetupTokenDto(passwordResetService.getPasswordSetupToken(username)));
    }

    @GetMapping("/validate-reset-token")
    @Operation(summary = "Validate a setup or password reset token without consuming it")
    public ResponseEntity<String> validateResetToken(@RequestParam @NotBlank @Size(max = 4096) String token) {
        passwordResetService.validateResetToken(token);
        return ok("Valid reset token");
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Set or reset a password and consume the token")
    public ResponseEntity<String> resetPassword(@Valid @RequestBody ResetPasswordDto request) {
        passwordResetService.resetPassword(request.token(), request.newPassword());
        return ok("Password reset");
    }

    @PostMapping("/register-okta")
    @Operation(summary = "Register or sync user after Okta login")
    public ResponseEntity<AuthResponseDto> registerOktaUser(@Valid @RequestBody OktaRegisterRequestDto request) {
        return ok(authService.registerOktaUser(request));
    }

    private static <T> ResponseEntity<T> ok(T body) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }
}
