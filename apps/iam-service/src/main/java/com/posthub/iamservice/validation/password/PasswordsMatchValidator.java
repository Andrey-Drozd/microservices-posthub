package com.posthub.iamservice.validation.password;

import com.posthub.iamservice.model.request.user.RegistrationUserRequest;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordsMatchValidator implements ConstraintValidator<PasswordsMatch, RegistrationUserRequest> {

    @Override
    public boolean isValid(
            RegistrationUserRequest value,
            ConstraintValidatorContext context)
    {
        if (value == null) {
            return true;
        }

        String password = value.getPassword();

        String confirmPassword = value.getConfirmPassword();

        if (password == null || confirmPassword == null) {
            return true;
        }

        boolean matches = password.equals(confirmPassword);

        if (matches) {
            return true;
        }

        context.disableDefaultConstraintViolation();

        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("confirmPassword")
                .addConstraintViolation();

        return false;
    }
}
