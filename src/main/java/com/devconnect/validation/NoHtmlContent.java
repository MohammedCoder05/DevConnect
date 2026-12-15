package com.devconnect.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Validates that a text field does not contain raw HTML tags ('<' or '>').
 */
@Documented
@Constraint(validatedBy = NoHtmlContentValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface NoHtmlContent {

    String message() default "HTML tags are not allowed";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
