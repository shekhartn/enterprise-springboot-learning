package com.example.enterpriselearning.validation;

import com.example.enterpriselearning.web.dto.ApplicationDecisionRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.util.StringUtils;

public class DecisionReasonValidator implements ConstraintValidator<ValidDecisionReason, ApplicationDecisionRequest> {

    @Override
    public boolean isValid(ApplicationDecisionRequest value, ConstraintValidatorContext context) {
        if (value == null || value.decision() == null) {
            return true;
        }
        if (value.decision() == ApplicationDecisionRequest.Decision.APPROVE) {
            return true;
        }
        return StringUtils.hasText(value.reason());
    }
}

