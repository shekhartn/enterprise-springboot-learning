package com.example.enterpriselearning.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/info", "/api/v1/public/**").permitAll()
                        .requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/opchub/auth/register",
                                "/api/v1/auth/logout-all", "/api/opchub/auth/logout-all").hasRole("GLOBAL_ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/get-setup-token", "/api/opchub/auth/get-setup-token").hasRole("GLOBAL_ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/register", "/api/opchub/auth/login",
                                "/api/v1/auth/refresh", "/api/opchub/auth/refresh",
                                "/api/v1/auth/forgot-password", "/api/opchub/auth/forgot-password",
                                "/api/v1/auth/reset-password", "/api/opchub/auth/reset-password",
                                "/api/v1/auth/register-okta", "/api/opchub/auth/register-okta", "/api/opchub/auth/register").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/validate-reset-token", "/api/opchub/auth/validate-reset-token").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/partners/**").hasAnyRole("USER", "REVIEWER", "ADMIN")
                        .anyRequest().permitAll())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            java.util.Set<String> names = new java.util.HashSet<>();
            java.util.List<String> roles = jwt.getClaimAsStringList("roles");
            if (roles != null) roles.forEach(role -> names.add(role.startsWith("ROLE_") ? role : "ROLE_" + role));
            // Bridge reference roles to the learning project's existing business authorization.
            if (names.contains("ROLE_GLOBAL_ADMIN") || names.contains("ROLE_NEW_INTEGRATION_ADMIN")) names.add("ROLE_ADMIN");
            if (names.contains("ROLE_NEW_INTEGRATION_VIEWER")) names.add("ROLE_REVIEWER");
            if (names.contains("ROLE_NEW_INTEGRATION_USER")) names.add("ROLE_USER");
            return names.stream().map(name -> (org.springframework.security.core.GrantedAuthority) new SimpleGrantedAuthority(name)).toList();
        });
        return converter;
    }
}

