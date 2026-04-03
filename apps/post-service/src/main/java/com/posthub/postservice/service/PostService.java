package com.posthub.postservice.service;

import com.posthub.postservice.model.dto.post.PostDTO;
import com.posthub.postservice.model.dto.post.PostSearchDTO;
import com.posthub.postservice.model.request.post.PostRequest;
import com.posthub.postservice.model.request.post.PostSearchRequest;
import com.posthub.postservice.model.request.post.UpdatePostRequest;
import com.posthub.postservice.model.response.IamResponse;
import com.posthub.postservice.model.response.PaginationResponse;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;

public interface PostService {
    @PreAuthorize("@postAccess.canReadPost(#postId)")
    IamResponse<PostDTO> getById(@P("postId") @NotNull Integer postId);

    @PreAuthorize("@postAccess.canCreatePost()")
    IamResponse<PostDTO> createPost(@NotNull Integer userId, @NotNull PostRequest postRequest);

    @PreAuthorize("@postAccess.canModifyPost(#postId)")
    IamResponse<PostDTO> updatePost(@P("postId") @NotNull Integer postId, @NotNull UpdatePostRequest updatePostRequest);

    @PreAuthorize("@postAccess.canModifyPost(#postId)")
    void softDeletePost(@P("postId") @NotNull Integer postId);

    @PreAuthorize("@postAccess.canReadAllPosts()")
    IamResponse<PaginationResponse<PostSearchDTO>> findAllPosts(Pageable pageable);

    @PreAuthorize("@postAccess.canReadUserPosts(#userId)")
    IamResponse<PaginationResponse<PostSearchDTO>> findAllPostsByUser(@P("userId") @NotNull Integer userId, Pageable pageable);

    @PreAuthorize("@postAccess.canReadAllPosts()")
    IamResponse<PaginationResponse<PostSearchDTO>> searchPosts(@NotNull PostSearchRequest request, Pageable pageable);

    @PreAuthorize("@postAccess.canReadUserPosts(#userId)")
    IamResponse<PaginationResponse<PostSearchDTO>> searchPostsByUser(
            @P("userId") @NotNull Integer userId,
            @NotNull PostSearchRequest request,
            Pageable pageable
    );

    @PreAuthorize("isAuthenticated()")
    boolean existsById(@P("postId") @NotNull Integer postId);
}
