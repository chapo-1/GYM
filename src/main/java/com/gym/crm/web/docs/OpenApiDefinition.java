package com.gym.crm.web.docs;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

@OpenAPIDefinition(
        info = @Info(
                title = "Gym CRM REST API",
                version = "v1",
                description = "RESTful API for managing gym trainees, trainers, trainer assignments, and training sessions."
        )
)
@SecurityScheme(
        name = OpenApiDefinition.BASIC_AUTH_SCHEME,
        type = SecuritySchemeType.HTTP,
        scheme = "basic",
        description = "HTTP Basic authentication using generated username and password"
)
public interface OpenApiDefinition {
    String BASIC_AUTH_SCHEME = "basicAuth";
}