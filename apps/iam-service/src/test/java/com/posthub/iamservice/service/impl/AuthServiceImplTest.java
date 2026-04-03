package com.posthub.iamservice.service.impl;

import com.posthub.iamservice.kafka.KafkaMessageService;
import com.posthub.iamservice.mapper.UserMapper;
import com.posthub.iamservice.model.dto.role.RoleDTO;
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
import com.posthub.iamservice.security.encrypt.JwtTokenProvider;
import com.posthub.iamservice.service.RefreshTokenService;
import com.posthub.iamservice.service.model.IamServiceUserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private KafkaMessageService kafkaMessageService;

    @InjectMocks
    private AuthServiceImpl authService;

    private User existingUser;
    private RefreshToken refreshToken;
    private UserProfileDTO profileDto;

    @BeforeEach
    void setUp() {

        existingUser = new User();
        existingUser.setId(1);
        existingUser.setUsername("testUser");
        existingUser.setEmail("test@gmail.com");
        existingUser.setPassword("encodedPassword");
        existingUser.setDeleted(false);
        existingUser.setLastLogin(LocalDateTime.now().minusDays(1));

        Role role = new Role();

        role.setName(IamServiceUserRole.USER.getRole());
        role.setUserSystemRole(IamServiceUserRole.USER);
        role.setActive(true);
        role.setCreatedBy("system");

        existingUser.setRoles(Set.of(role));

        refreshToken = new RefreshToken();
        refreshToken.setId(10);
        refreshToken.setToken("refresh_token_123");
        refreshToken.setUser(existingUser);

        profileDto = UserProfileDTO.builder()
                .id(existingUser.getId())
                .username(existingUser.getUsername())
                .email(existingUser.getEmail())
                .token("access_token_123")
                .refreshToken(refreshToken.getToken())
                .roles(List.of(new RoleDTO(1, "USER")))
                .build();
    }

    @Test
    @DisplayName("login: валидные креды → обновляет lastLogin, генерирует access/refresh и возвращает UserProfileDTO")
    void login_whenValidCredentials_returnsProfileWithTokens() {

        LoginRequest request = new LoginRequest();
        request.setEmail(existingUser.getEmail());
        request.setPassword("plainPassword");

        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(null);

        when(userRepository.findByEmailAndDeletedFalse(existingUser.getEmail()))
                .thenReturn(Optional.of(existingUser));

        when(jwtTokenProvider.generateToken(existingUser)).thenReturn("access_token_123");
        when(refreshTokenService.generateUpdateRefreshTokenByUser(existingUser)).thenReturn(refreshToken);

        when(userMapper.toUserProfileDTO(existingUser, "access_token_123", refreshToken.getToken()))
                .thenReturn(profileDto);

        IamResponse<UserProfileDTO> response = authService.login(request);

        assertThat(response).isNotNull();
        assertThat(response.getPayload()).isEqualTo(profileDto);

        ArgumentCaptor<Authentication> authCaptor = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(authCaptor.capture());

        Authentication authentication = authCaptor.getValue();
        assertThat(authentication).isInstanceOf(UsernamePasswordAuthenticationToken.class);
        UsernamePasswordAuthenticationToken token = (UsernamePasswordAuthenticationToken) authentication;
        assertThat(token.getPrincipal()).isEqualTo(existingUser.getEmail());
        assertThat(token.getCredentials()).isEqualTo("plainPassword");

        assertThat(existingUser.getLastLogin()).isNotNull();
        assertThat(existingUser.getLastLogin()).isAfter(LocalDateTime.now().minusMinutes(1));
        verify(userRepository).save(existingUser);

        verify(jwtTokenProvider).generateToken(existingUser);
        verify(refreshTokenService).generateUpdateRefreshTokenByUser(existingUser);
        verify(userMapper).toUserProfileDTO(existingUser, "access_token_123", refreshToken.getToken());
    }

    @Test
    @DisplayName("login: невалидные креды → InvalidDataException и не трогаем репозиторий/токены")
    void login_whenInvalidCredentials_throwsInvalidDataException() {

        LoginRequest request = new LoginRequest();
        request.setEmail("test@gmail.com");
        request.setPassword("wrong");

        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidDataException.class);

        verify(userRepository, never()).findByEmailAndDeletedFalse(any());
        verify(userRepository, never()).save(any());
        verify(jwtTokenProvider, never()).generateToken(any());
        verify(refreshTokenService, never()).generateUpdateRefreshTokenByUser(any());
        verify(userMapper, never()).toUserProfileDTO(any(), any(), any());
    }

    @Test
    @DisplayName("login: аутентификация прошла, но user не найден/удалён → InvalidDataException")
    void login_whenUserNotFoundAfterAuth_throwsInvalidDataException() {

        LoginRequest request = new LoginRequest();
        request.setEmail("missing@mail.com");
        request.setPassword("plainPassword");

        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(null);
        when(userRepository.findByEmailAndDeletedFalse(request.getEmail())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidDataException.class);

        verify(jwtTokenProvider, never()).generateToken(any());
        verify(refreshTokenService, never()).generateUpdateRefreshTokenByUser(any());
        verify(userMapper, never()).toUserProfileDTO(any(), any(), any());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("refreshAccessToken: валидный refresh → выдаём новый access-token и возвращаем профиль")
    void refreshAccessToken_whenValidRefresh_returnsProfile() {

        when(refreshTokenService.validateRefreshTokenByToken("refresh_token_123"))
                .thenReturn(refreshToken);
        when(jwtTokenProvider.generateToken(existingUser)).thenReturn("access_token_123");
        when(userMapper.toUserProfileDTO(existingUser, "access_token_123", refreshToken.getToken()))
                .thenReturn(profileDto);

        IamResponse<UserProfileDTO> response = authService.refreshAccessToken("refresh_token_123");

        assertThat(response).isNotNull();
        assertThat(response.getPayload()).isEqualTo(profileDto);

        verify(refreshTokenService).validateRefreshTokenByToken("refresh_token_123");
        verify(jwtTokenProvider).generateToken(existingUser);
        verify(userMapper).toUserProfileDTO(existingUser, "access_token_123", refreshToken.getToken());
    }

    @Test
    @DisplayName("registrationUser: валидный запрос → кодирует пароль, назначает роль USER и возвращает профиль")
    void registrationUser_whenValidRequest_createsUserWithDefaultRole() {

        RegistrationUserRequest request = new RegistrationUserRequest();
        request.setUsername("newUser");
        request.setEmail("newuser@mail.com");
        request.setPassword("Password@123");
        request.setConfirmPassword("Password@123");

        when(userRepository.existsByUsername(request.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);

        User newUser = new User();
        newUser.setUsername(request.getUsername());
        newUser.setEmail(request.getEmail());
        when(userMapper.toRegistrationUser(request)).thenReturn(newUser);

        when(passwordEncoder.encode(request.getPassword())).thenReturn("encodedPassword");

        Role defaultRole = new Role();
        defaultRole.setName(IamServiceUserRole.USER.getRole());
        defaultRole.setUserSystemRole(IamServiceUserRole.USER);
        defaultRole.setActive(true);
        defaultRole.setCreatedBy("system");
        when(roleRepository.findByName(IamServiceUserRole.USER.getRole()))
                .thenReturn(Optional.of(defaultRole));

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0, User.class));

        when(jwtTokenProvider.generateToken(newUser)).thenReturn("access_token_123");
        when(refreshTokenService.generateUpdateRefreshTokenByUser(newUser)).thenReturn(refreshToken);
        when(userMapper.toUserProfileDTO(newUser, "access_token_123", refreshToken.getToken()))
                .thenReturn(profileDto);

        IamResponse<UserProfileDTO> response = authService.registrationUser(request);

        assertThat(response).isNotNull();
        assertThat(response.getPayload()).isEqualTo(profileDto);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();

        assertThat(savedUser.getPassword()).isEqualTo("encodedPassword");
        assertThat(savedUser.getRoles())
                .isNotNull()
                .isNotEmpty()
                .anyMatch(role -> IamServiceUserRole.USER.getRole().equals(role.getName()));

        verify(roleRepository).findByName(IamServiceUserRole.USER.getRole());
        verify(passwordEncoder).encode(request.getPassword());
    }

    @Test
    @DisplayName("registrationUser: username занят → DataExistException и не идём дальше")
    void registrationUser_whenUsernameExists_throwsDataExistException() {

        RegistrationUserRequest request = new RegistrationUserRequest();
        request.setUsername("existing");
        request.setEmail("new@mail.com");
        request.setPassword("Password@123");
        request.setConfirmPassword("Password@123");

        when(userRepository.existsByUsername(request.getUsername())).thenReturn(true);

        assertThatThrownBy(() -> authService.registrationUser(request))
                .isInstanceOf(DataExistException.class);

        verify(userRepository).existsByUsername(request.getUsername());
        verify(userRepository, never()).existsByEmail(any());
        verify(userMapper, never()).toRegistrationUser(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("registrationUser: роль USER не найдена → NotFoundException и пользователь не сохраняется")
    void registrationUser_whenDefaultRoleMissing_throwsNotFoundException() {

        RegistrationUserRequest request = new RegistrationUserRequest();
        request.setUsername("newUser");
        request.setEmail("newuser@mail.com");
        request.setPassword("Password@123");
        request.setConfirmPassword("Password@123");

        when(userRepository.existsByUsername(request.getUsername())).thenReturn(false);
        when(userRepository.existsByEmail(request.getEmail())).thenReturn(false);

        when(userMapper.toRegistrationUser(request)).thenReturn(new User());
        when(passwordEncoder.encode(request.getPassword())).thenReturn("encodedPassword");
        when(roleRepository.findByName(IamServiceUserRole.USER.getRole())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.registrationUser(request))
                .isInstanceOf(NotFoundException.class);

        verify(userRepository, never()).save(any());
        verify(jwtTokenProvider, never()).generateToken(any());
        verify(refreshTokenService, never()).generateUpdateRefreshTokenByUser(any());
    }
}
