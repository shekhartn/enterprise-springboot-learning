package com.example.enterpriselearning.exception;

import org.springframework.http.HttpStatus;

public class ExternalSystemException extends BusinessException {

    public ExternalSystemException(String message) {
        super(HttpStatus.BAD_GATEWAY, "EXTERNAL_SYSTEM_ERROR", message);
    }
}

