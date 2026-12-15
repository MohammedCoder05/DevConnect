package com.devconnect.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Rejects strings containing '<' or '>' characters. Null values are permitted.
 */
public class NoHtmlContentValidator implements ConstraintValidator<NoHtmlContent, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return !value.contains("<") && !value.contains(">");
    }
}
