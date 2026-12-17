package com.example.enterpriselearning.exception;

import org.springframework.http.HttpStatus;

public class FeatureDisabledException extends BusinessException {

    public FeatureDisabledException(String message) {
        super(HttpStatus.SERVICE_UNAVAILABLE, "FEATURE_DISABLED", message);
    }
}

