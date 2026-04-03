package com.posthub.iamservice.service.impl;

import com.posthub.iamservice.mapper.UserMapper;
import com.posthub.iamservice.model.constants.ApiErrorMessage;
import com.posthub.iamservice.model.dto.user.UserDTO;
import com.posthub.iamservice.model.dto.user.UserOwnerDTO;
import com.posthub.iamservice.model.dto.user.UserOwnersDTO;
import com.posthub.iamservice.model.dto.user.UserSearchDTO;
import com.posthub.iamservice.model.entity.User;
import com.posthub.iamservice.model.exception.NotFoundException;
import com.posthub.iamservice.model.request.user.UpdateUserRequest;
import com.posthub.iamservice.model.request.user.UserSearchRequest;
import com.posthub.iamservice.model.response.IamResponse;
import com.posthub.iamservice.model.response.PaginationResponse;
import com.posthub.iamservice.repository.UserRepository;
import com.posthub.iamservice.repository.criteria.UserSearchCriteria;
import com.posthub.iamservice.service.UserService;
import com.posthub.iamservice.kafka.KafkaMessageService;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final KafkaMessageService kafkaMessageService;

    public UserServiceImpl(UserRepository userRepository, UserMapper userMapper, KafkaMessageService kafkaMessageService) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.kafkaMessageService = kafkaMessageService;
    }

    @Override
    public IamResponse<UserDTO> getById(@NotNull Integer userId) {
        User user = userRepository.findByIdAndDeletedFalse(userId)
                .orElseThrow(() -> new NotFoundException(
                        ApiErrorMessage.USER_NOT_FOUND_BY_ID.getMessage(userId)
                ));

        UserDTO userDTO = userMapper.toUserDTO(user);
        return IamResponse.createSuccessful(userDTO);
    }

    @Override
    public IamResponse<UserOwnerDTO> getOwnerById(@NotNull Integer userId) {
        User user = userRepository.findByIdAndDeletedFalse(userId)
                .orElseThrow(() -> new NotFoundException(
                        ApiErrorMessage.USER_NOT_FOUND_BY_ID.getMessage(userId)
                ));

        UserOwnerDTO ownerDTO = UserOwnerDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .build();

        return IamResponse.createSuccessful(ownerDTO);
    }

    @Override
    public IamResponse<UserOwnersDTO> getOwnersByIds(@NotNull List<Integer> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return IamResponse.createSuccessful(new UserOwnersDTO(List.of()));
        }

        List<UserOwnerDTO> owners = userRepository.findAllByIdInAndDeletedFalse(userIds)
                .stream()
                .map(user -> UserOwnerDTO.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .build())
                .toList();

        return IamResponse.createSuccessful(new UserOwnersDTO(owners));
    }

    @Override
    public IamResponse<UserDTO> updateUser(@NotNull Integer userId, @NotNull UpdateUserRequest request) {
        User user = userRepository.findByIdAndDeletedFalse(userId)
                .orElseThrow(() -> new NotFoundException(
                        ApiErrorMessage.USER_NOT_FOUND_BY_ID.getMessage(userId)
                ));

        userMapper.updateUser(user, request);
        user.setUpdated(LocalDateTime.now());
        user = userRepository.save(user);

        kafkaMessageService.sendUserUpdatedMessage(user.getId(), user.getUsername());

        UserDTO userDTO = userMapper.toUserDTO(user);

        return IamResponse.createSuccessful(userDTO);
    }

    @Override
    public void softDeleteUser(@NotNull Integer userId) {
        User user = userRepository.findByIdAndDeletedFalse(userId)
                .orElseThrow(() -> new NotFoundException(
                        ApiErrorMessage.USER_NOT_FOUND_BY_ID.getMessage(userId)
                ));

        user.setDeleted(true);
        userRepository.save(user);

        kafkaMessageService.sendUserDeletedMessage(user.getId(), user.getUsername());
    }

    @Override
    public IamResponse<PaginationResponse<UserSearchDTO>> findAllUsers(Pageable pageable) {
        Page<UserSearchDTO> page = userRepository.findAll(pageable)
                .map(userMapper::toUserSearchDTO);

        PaginationResponse<UserSearchDTO> response = PaginationResponse.<UserSearchDTO>builder()
                .content(page.getContent())
                .pagination(
                        PaginationResponse.Pagination.builder()
                                .total(page.getTotalElements())
                                .limit(pageable.getPageSize())
                                .page(page.getNumber() + 1)
                                .pages(page.getTotalPages())
                                .build()
                )
                .build();

        return IamResponse.createSuccessful(response);
    }

    @Override
    public IamResponse<PaginationResponse<UserSearchDTO>> searchUsers(@NotNull UserSearchRequest request, Pageable pageable) {
        Specification<User> specification = new UserSearchCriteria(request);

        Page<UserSearchDTO> page = userRepository.findAll(specification, pageable)
                .map(userMapper::toUserSearchDTO);

        PaginationResponse<UserSearchDTO> response = PaginationResponse.<UserSearchDTO>builder()
                .content(page.getContent())
                .pagination(
                        PaginationResponse.Pagination.builder()
                                .total(page.getTotalElements())
                                .limit(pageable.getPageSize())
                                .page(page.getNumber() + 1)
                                .pages(page.getTotalPages())
                                .build()
                )
                .build();

        return IamResponse.createSuccessful(response);
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return getUserDetails(email, userRepository);
    }

    static UserDetails getUserDetails(String email, UserRepository userRepository) {

        User user = userRepository.findByEmailAndDeletedFalse(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        ApiErrorMessage.EMAIL_NOT_FOUND.getMessage()
                ));

        return new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                user.getPassword(),
                user.getRoles()
                        .stream()
                        .map(role -> new SimpleGrantedAuthority(role.getName()))
                        .collect(Collectors.toList())
        );
    }
}
