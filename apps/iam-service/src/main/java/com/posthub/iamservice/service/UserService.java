package com.posthub.iamservice.service;

import com.posthub.iamservice.model.dto.user.UserDTO;
import com.posthub.iamservice.model.dto.user.UserOwnerDTO;
import com.posthub.iamservice.model.dto.user.UserOwnersDTO;
import com.posthub.iamservice.model.dto.user.UserSearchDTO;
import com.posthub.iamservice.model.request.user.UpdateUserRequest;
import com.posthub.iamservice.model.request.user.UserSearchRequest;
import com.posthub.iamservice.model.response.IamResponse;
import com.posthub.iamservice.model.response.PaginationResponse;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.List;

public interface UserService extends UserDetailsService {

    @PreAuthorize("@userAccess.canReadUser(#userId)")
    IamResponse<UserDTO> getById(@P("userId") @NotNull Integer userId);

    @PreAuthorize("isAuthenticated()")
    IamResponse<UserOwnerDTO> getOwnerById(@P("userId") @NotNull Integer userId);

    @PreAuthorize("isAuthenticated()")
    IamResponse<UserOwnersDTO> getOwnersByIds(@NotNull List<Integer> userIds);

    @PreAuthorize("@userAccess.canModifyUser(#userId)")
    IamResponse<UserDTO> updateUser(@P("userId") @NotNull Integer userId, @NotNull UpdateUserRequest request);

    @PreAuthorize("@userAccess.canModifyUser(#userId)")
    void softDeleteUser(@P("userId") @NotNull Integer userId);

    @PreAuthorize("@userAccess.canReadAllUsers()")
    IamResponse<PaginationResponse<UserSearchDTO>> findAllUsers(Pageable pageable);

    @PreAuthorize("@userAccess.canReadAllUsers()")
    IamResponse<PaginationResponse<UserSearchDTO>> searchUsers(@NotNull UserSearchRequest request, Pageable pageable);
}
