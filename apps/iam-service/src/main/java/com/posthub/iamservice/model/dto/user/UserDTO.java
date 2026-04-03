package com.posthub.iamservice.model.dto.user;

import com.posthub.iamservice.model.dto.role.RoleDTO;
import com.posthub.iamservice.model.enums.RegistrationStatus;
import lombok.Builder;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Builder
public record UserDTO(
        Integer id,
        String username,
        String email,
        LocalDateTime created,
        LocalDateTime lastLogin,
        RegistrationStatus registrationStatus,
        List<RoleDTO> roles
) implements Serializable {}
