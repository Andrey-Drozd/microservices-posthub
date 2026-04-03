package com.posthub.iamservice.model.dto.user;

import java.io.Serializable;
import java.util.List;

public record UserOwnersDTO(
        List<UserOwnerDTO> owners
) implements Serializable {}
