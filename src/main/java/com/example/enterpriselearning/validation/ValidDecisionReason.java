package com.example.enterpriselearning.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Constraint(validatedBy = DecisionReasonValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidDecisionReason {

    String message() default "Reason is required when decision is REJECTED";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}

