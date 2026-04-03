package com.posthub.iamservice.model.dto.user;

import com.posthub.iamservice.model.dto.role.RoleDTO;
import com.posthub.iamservice.model.enums.RegistrationStatus;
import lombok.Builder;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Builder
public record UserProfileDTO(
        Integer id,
        String username,
        String email,

        RegistrationStatus registrationStatus,
        LocalDateTime lastLogin,

        String token,
        String refreshToken,
        List<RoleDTO> roles
) implements Serializable {}
