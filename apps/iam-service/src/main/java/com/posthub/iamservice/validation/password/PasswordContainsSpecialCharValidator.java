package com.posthub.iamservice.validation.password;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordContainsSpecialCharValidator implements ConstraintValidator<PasswordContainsSpecialChar, String> {

    private static final String SPECIAL_CHAR_REGEX = ".*[^\\p{Alnum}].*";

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {

        if (value == null) {
            return true;
        }

        return value.matches(SPECIAL_CHAR_REGEX);
    }
}
