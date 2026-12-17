package com.example.enterpriselearning.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Constraint(validatedBy = PartnerExternalIdValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface PartnerExternalId {

    String message() default "External ID must be uppercase letters, digits, or dashes (3-30 chars)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

