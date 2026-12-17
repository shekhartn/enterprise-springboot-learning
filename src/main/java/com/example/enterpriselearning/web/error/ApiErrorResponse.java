package com.example.enterpriselearning.web.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

public record ApiErrorResponse(
        String message,
        String code,
        int statusCode,
        Instant timestamp,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) Map<String, String> fieldErrors
) {
}

