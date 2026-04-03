package com.posthub.iamservice.model.request.user;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

@Data
public class LoginRequest implements Serializable {

    @NotBlank
    private String email;

    @NotBlank
    private String password;
}
