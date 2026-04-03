package com.posthub.iamservice.validation.password;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = PasswordContainsSpecialCharValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface PasswordContainsSpecialChar {

    String message() default "Пароль должен содержать хотя бы один специальный символ";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
