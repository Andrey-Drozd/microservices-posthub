package com.posthub.iamservice.service.impl;

import com.posthub.iamservice.kafka.KafkaMessageService;
import com.posthub.iamservice.mapper.UserMapper;
import com.posthub.iamservice.model.dto.role.RoleDTO;
import com.posthub.iamservice.model.dto.user.UserDTO;
import com.posthub.iamservice.model.entity.User;
import com.posthub.iamservice.model.exception.NotFoundException;
import com.posthub.iamservice.model.request.user.UpdateUserRequest;
import com.posthub.iamservice.model.response.IamResponse;
import com.posthub.iamservice.repository.UserRepository;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)

class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @Mock
    private KafkaMessageService kafkaMessageService;

    @InjectMocks
    private UserServiceImpl userService;

    private User existingUser;
    private UserDTO existingUserDto;

    @BeforeEach
    void setUp() {

        existingUser = new User();
        existingUser.setId(1);
        existingUser.setUsername("testUser");
        existingUser.setEmail("testuser@gmail.com");
        existingUser.setPassword("encodedPassword");
        existingUser.setCreated(LocalDateTime.now().minusDays(1));
        existingUser.setUpdated(LocalDateTime.now().minusDays(1));
        existingUser.setDeleted(false);

        existingUserDto = UserDTO.builder()
                .id(existingUser.getId())
                .username(existingUser.getUsername())
                .email(existingUser.getEmail())
                .created(existingUser.getCreated())
                .lastLogin(existingUser.getLastLogin())
                .registrationStatus(existingUser.getRegistrationStatus())
                .roles(List.of(new RoleDTO(1, "USER")))
                .build();
    }

    @Test
    @DisplayName("getById: когда пользователь существует — возвращаем IamResponse с UserDTO")
    void getById_whenUserExists_returnsIamResponseWithUserDTO() {

        when(userRepository.findByIdAndDeletedFalse(1)).thenReturn(Optional.of(existingUser));
        when(userMapper.toUserDTO(existingUser)).thenReturn(existingUserDto);

        IamResponse<UserDTO> response = userService.getById(1);

        assertThat(response).isNotNull();
        assertThat(response.getPayload()).isEqualTo(existingUserDto);

        verify(userRepository).findByIdAndDeletedFalse(1);
        verify(userMapper).toUserDTO(existingUser);
    }

    @Test
    @DisplayName("getById: когда пользователя нет — бросаем NotFoundException")
    void getById_whenUserNotFound_throwsNotFoundException() {

        when(userRepository.findByIdAndDeletedFalse(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getById(999))
                .isInstanceOf(NotFoundException.class);

        verify(userRepository).findByIdAndDeletedFalse(999);
        verify(userMapper, never()).toUserDTO(any());
    }

    @Test
    @DisplayName("updateUser: обновляем пользователя и сохраняем в БД (через repository.save)")
    void updateUser_whenUserExists_updatesAndSaves() {

        LocalDateTime originalCreated = existingUser.getCreated();

        UpdateUserRequest request = new UpdateUserRequest();
        request.setUsername("newUsername");
        request.setEmail("new@mail.com");
        request.setPassword("newPassword");

        when(userRepository.findByIdAndDeletedFalse(1)).thenReturn(Optional.of(existingUser));

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0, User.class));

        when(userMapper.toUserDTO(any(User.class))).thenReturn(existingUserDto);

        IamResponse<UserDTO> response = userService.updateUser(1, request);

        assertThat(response).isNotNull();
        assertThat(response.getPayload()).isEqualTo(existingUserDto);

        verify(userMapper).updateUser(existingUser, request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertThat(savedUser.getUpdated()).isNotNull();
        assertThat(savedUser.getUpdated()).isAfter(originalCreated);
    }

    @Test
    @DisplayName("softDeleteUser: помечаем пользователя удалённым (deleted=true) и сохраняем")
    void softDeleteUser_marksDeletedAndSaves() {

        when(userRepository.findByIdAndDeletedFalse(1)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0, User.class));

        userService.softDeleteUser(1);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getDeleted()).isTrue();
    }
}
