package com.example.enterpriselearning.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class PartnerExternalIdValidator implements ConstraintValidator<PartnerExternalId, String> {

    private static final Pattern PATTERN = Pattern.compile("^[A-Z0-9-]{3,30}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value != null && PATTERN.matcher(value).matches();
    }
}

