package com.posthub.iamservice.service.impl;

import com.posthub.iamservice.mapper.UserMapper;
import com.posthub.iamservice.model.constants.ApiErrorMessage;
import com.posthub.iamservice.model.dto.user.UserProfileDTO;
import com.posthub.iamservice.model.entity.RefreshToken;
import com.posthub.iamservice.model.entity.Role;
import com.posthub.iamservice.model.entity.User;
import com.posthub.iamservice.model.exception.DataExistException;
import com.posthub.iamservice.model.exception.InvalidDataException;
import com.posthub.iamservice.model.exception.NotFoundException;
import com.posthub.iamservice.model.request.user.LoginRequest;
import com.posthub.iamservice.model.request.user.RegistrationUserRequest;
import com.posthub.iamservice.model.response.IamResponse;
import com.posthub.iamservice.repository.RoleRepository;
import com.posthub.iamservice.repository.UserRepository;
import com.posthub.iamservice.kafka.KafkaMessageService;
import com.posthub.iamservice.security.encrypt.JwtTokenProvider;
import com.posthub.iamservice.service.AuthService;
import com.posthub.iamservice.service.RefreshTokenService;
import com.posthub.iamservice.service.model.IamServiceUserRole;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final RoleRepository roleRepository;
    private final KafkaMessageService kafkaMessageService;

    @Override
    public IamResponse<UserProfileDTO> login(@NotNull LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getPassword()
                    )
            );
        } catch (BadCredentialsException | UsernameNotFoundException | InternalAuthenticationServiceException e) {
            throw new InvalidDataException(
                    ApiErrorMessage.INVALID_USER_OR_PASSWORD.getMessage()
            );
        }

        User user = userRepository
                .findByEmailAndDeletedFalse(request.getEmail())
                .orElseThrow(
                        () -> new InvalidDataException(ApiErrorMessage.INVALID_USER_OR_PASSWORD.getMessage())
                );

        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        String token = jwtTokenProvider.generateToken(user);

        RefreshToken refreshToken = refreshTokenService.generateUpdateRefreshTokenByUser(user);

        UserProfileDTO userProfileDTO = userMapper.toUserProfileDTO(user, token, refreshToken.getToken());

        return IamResponse.createSuccessfulWithNewToken(userProfileDTO);
    }

    @Override
    public IamResponse<UserProfileDTO> refreshAccessToken(String refreshToken) {
        RefreshToken newRefreshToken = refreshTokenService.validateRefreshTokenByToken(refreshToken);

        User user = newRefreshToken.getUser();

        String accessToken = jwtTokenProvider.generateToken(user);

        return IamResponse.createSuccessfulWithNewToken(userMapper.toUserProfileDTO(user, accessToken, newRefreshToken.getToken()));
    }

    @Override
    public IamResponse<UserProfileDTO> registrationUser(@NotNull RegistrationUserRequest request) {

        if (userRepository.existsByUsername(request.getUsername())) {
            throw new DataExistException(ApiErrorMessage.USER_ALREADY_EXISTS.getMessage(request.getUsername()));
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DataExistException(ApiErrorMessage.USER_EMAIL_ALREADY_EXISTS.getMessage(request.getEmail()));
        }

        User newUser = userMapper.toRegistrationUser(request);
        newUser.setPassword(passwordEncoder.encode(request.getPassword()));

        Role role = roleRepository.findByName(IamServiceUserRole.USER.getRole())
                .orElseThrow(() -> new NotFoundException((ApiErrorMessage.USER_ROLE_NOT_FOUND.getMessage())));

        Set<Role> roles = new HashSet<>();
        roles.add(role);
        newUser.setRoles(roles);
        userRepository.save(newUser);

        kafkaMessageService.sendUserCreatedMessage(newUser.getId(), newUser.getUsername());

        String token = jwtTokenProvider.generateToken(newUser);
        RefreshToken refreshToken = refreshTokenService.generateUpdateRefreshTokenByUser(newUser);
        UserProfileDTO userProfileDTO = userMapper.toUserProfileDTO(newUser, token, refreshToken.getToken());

        return IamResponse.createSuccessfulWithNewToken(userProfileDTO);
    }
}
