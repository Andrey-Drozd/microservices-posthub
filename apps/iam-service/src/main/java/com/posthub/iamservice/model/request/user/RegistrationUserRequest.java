package com.posthub.iamservice.model.request.user;

import com.posthub.iamservice.validation.password.PasswordContainsSpecialChar;
import com.posthub.iamservice.validation.password.PasswordsMatch;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

@Data
@PasswordsMatch(message = "Passwords do not match")
public class RegistrationUserRequest implements Serializable {

    @NotBlank(message = "Username cannot be empty")
    @Size(max = 30)
    private String username;

    @NotBlank(message = "Email cannot be empty")
    @Size(max = 50)
    private String email;

    @NotBlank(message = "Password cannot be empty")
    @Size(min = 9, max = 80, message = "Password must be longer than 8 characters")
    @PasswordContainsSpecialChar
    private String password;

    @NotBlank(message = "Confirm password cannot be empty")
    @Size(max = 80)
    private String confirmPassword;
}
