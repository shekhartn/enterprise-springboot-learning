package com.example.enterpriselearning.config;

import com.example.enterpriselearning.web.IntegrationApplicationController;
import com.example.enterpriselearning.web.PartnerController;
import com.example.enterpriselearning.web.PublicController;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OpenApiConfigTest {

    @Test
    void openApiDescribesBearerJwtAuthentication() {
        OpenAPI api = new OpenApiConfig().openApi();
        SecurityScheme scheme = api.getComponents().getSecuritySchemes().get("bearerAuth");

        assertThat(api.getInfo().getTitle()).isEqualTo("Partner Integration Management API");
        assertThat(scheme.getType()).isEqualTo(SecurityScheme.Type.HTTP);
        assertThat(scheme.getScheme()).isEqualTo("bearer");
        assertThat(scheme.getBearerFormat()).isEqualTo("JWT");
    }

    @Test
    void protectedControllersDeclareBearerAuthenticationButPublicControllerDoesNot() {
        assertThat(PartnerController.class.getAnnotation(SecurityRequirement.class).name()).isEqualTo("bearerAuth");
        assertThat(IntegrationApplicationController.class.getAnnotation(SecurityRequirement.class).name()).isEqualTo("bearerAuth");
        assertThat(PublicController.class.getAnnotation(SecurityRequirement.class)).isNull();
    }
}
