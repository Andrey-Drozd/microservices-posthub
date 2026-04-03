package com.posthub.iamservice.model.dto.user;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.io.Serializable;
import java.util.List;

public record UserOwnersRequest(
        @NotEmpty
        @Size(max = 200)
        List<@NotNull Integer> ids
) implements Serializable {}
