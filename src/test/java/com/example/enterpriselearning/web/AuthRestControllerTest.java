package com.example.enterpriselearning.web;

import com.example.enterpriselearning.auth.AuthDtos.*;
import com.example.enterpriselearning.auth.AuthService;
import com.example.enterpriselearning.auth.PasswordResetService;
import com.example.enterpriselearning.config.SecurityConfig;
import com.example.enterpriselearning.web.error.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import java.util.Set;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(AuthRestControllerTest.Config.class)
@WebAppConfiguration
@ActiveProfiles("local-auth")
class AuthRestControllerTest {
    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, AuthRestController.class, GlobalExceptionHandler.class})
    static class Config {
        @Bean AuthService authService() { return mock(AuthService.class); }
        @Bean PasswordResetService passwordResetService() { return mock(PasswordResetService.class); }
        @Bean JwtDecoder jwtDecoder() { return mock(JwtDecoder.class); }
    }

    @Autowired WebApplicationContext context;
    @Autowired AuthService auth;
    @Autowired PasswordResetService resetService;
    MockMvc mvc;

    @BeforeEach void setUp() {
        reset(auth, resetService);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/opchub/auth", "/api/v1/auth"})
    void exposesEveryReferenceContract(String base) throws Exception {
        var pair = new AuthResponseDto("access", "refresh", "Bearer", 900000L);
        when(auth.register(any())).thenReturn(new UserDto(1L, "alice@example.com",
                Set.of(Role.ROLE_NEW_INTEGRATION_USER), false, true, true, true, false));
        when(auth.login(any())).thenReturn(pair);
        when(auth.refresh(any())).thenReturn(pair);
        when(auth.registerOktaUser(any())).thenReturn(pair);
        when(resetService.getPasswordSetupToken("alice@example.com")).thenReturn("setup");

        mvc.perform(post(base + "/register").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GLOBAL_ADMIN")))
                .contentType("application/json").content("{\"username\":\"alice@example.com\",\"roles\":[\"ROLE_NEW_INTEGRATION_USER\"]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_NEW_INTEGRATION_USER"));
        mvc.perform(post(base + "/login").contentType("application/json")
                .content("{\"username\":\"alice\",\"password\":\"correct-password\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.expiresIn").value(900000))
                .andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(post(base + "/refresh").contentType("application/json").content("{\"refreshToken\":\"refresh\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tokenType").value("Bearer"));
        mvc.perform(post(base + "/logout").with(jwt().jwt(j -> j.subject("alice")))
                .contentType("application/json").content("{\"refreshToken\":\"refresh\"}"))
                .andExpect(status().isOk()).andExpect(content().string(""));
        verify(auth).logout(new RefreshTokenDto("refresh"), "alice");
        mvc.perform(post(base + "/logout-all").param("username", "alice")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GLOBAL_ADMIN"))))
                .andExpect(status().isOk()).andExpect(content().string(""));
        mvc.perform(post(base + "/forgot-password").param("username", "alice@example.com"))
                .andExpect(status().isOk()).andExpect(content().string("Reset link sent"));
        mvc.perform(get(base + "/get-setup-token").param("username", "alice@example.com")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GLOBAL_ADMIN"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").value("setup"));
        mvc.perform(get(base + "/validate-reset-token").param("token", "setup"))
                .andExpect(status().isOk()).andExpect(content().string("Valid reset token"));
        mvc.perform(post(base + "/reset-password").contentType("application/json")
                .content("{\"token\":\"setup\",\"newPassword\":\"correct-password\"}"))
                .andExpect(status().isOk()).andExpect(content().string("Password reset"));
        verify(resetService).resetPassword("setup", "correct-password");
        mvc.perform(post(base + "/register-okta").contentType("application/json")
                .content("{\"token\":\"okta-access\",\"idToken\":\"okta-id\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accessToken").value("access"));
        verify(auth).registerOktaUser(new OktaRegisterRequestDto("okta-access", "okta-id"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/opchub/auth", "/api/v1/auth"})
    void protectsAdministrationAndValidatesInput(String base) throws Exception {
        mvc.perform(get(base + "/get-setup-token").param("username", "alice")).andExpect(status().isUnauthorized());
        mvc.perform(get(base + "/get-setup-token").param("username", "alice").with(jwt()))
                .andExpect(status().isForbidden());
        mvc.perform(post(base + "/register").with(jwt()).contentType("application/json").content("{\"username\":\"alice\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post(base + "/logout-all").param("username", "alice").with(jwt())).andExpect(status().isForbidden());
        mvc.perform(post(base + "/logout").contentType("application/json").content("{\"refreshToken\":\"r\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(base + "/forgot-password")).andExpect(status().isBadRequest());
        mvc.perform(get(base + "/validate-reset-token").param("token", " ")).andExpect(status().isBadRequest());
        mvc.perform(post(base + "/reset-password").contentType("application/json").content("{\"token\":\"\",\"newPassword\":\"short\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(auth, resetService);
    }
}
