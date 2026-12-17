package com.example.enterpriselearning.integration;

import com.example.enterpriselearning.config.IntegrationClientProperties;
import com.example.enterpriselearning.exception.ExternalSystemException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OAuth2TokenProvider {

    private final OAuth2AuthorizedClientManager authorizedClientManager;
    private final IntegrationClientProperties integrationClientProperties;

    public String getAccessToken() {
        OAuth2AuthorizeRequest request = OAuth2AuthorizeRequest
                .withClientRegistrationId(integrationClientProperties.registrationId())
                .principal("enterprise-learning-service")
                .build();

        OAuth2AuthorizedClient authorizedClient = authorizedClientManager.authorize(request);
        if (authorizedClient == null || authorizedClient.getAccessToken() == null) {
            throw new ExternalSystemException("Unable to retrieve OAuth2 access token for outbound client-credentials flow");
        }
        return authorizedClient.getAccessToken().getTokenValue();
    }
}

